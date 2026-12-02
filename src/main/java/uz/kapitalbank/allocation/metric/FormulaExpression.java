package uz.kapitalbank.allocation.metric;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Arithmetic expression over metric codes written as {@code {CODE}}, for example
 * {@code {ATM_P2P_CNT} / {ATM_TRN_CNT} * 100}.
 * <p>
 * Supports numbers, {@code + - * /}, unary minus and parentheses.
 */
public final class FormulaExpression {

    private final Node root;
    private final Set<String> metricCodes;

    private FormulaExpression(Node root, Set<String> metricCodes) {
        this.root = root;
        this.metricCodes = metricCodes;
    }

    /**
     * @throws FormulaSyntaxException when the text is not a valid expression
     */
    public static FormulaExpression parse(String text) {
        Parser parser = new Parser(text == null ? "" : text);
        Node root = parser.parseExpression();
        parser.expectEnd();
        return new FormulaExpression(root, parser.codes);
    }

    public Set<String> metricCodes() {
        return metricCodes;
    }

    /**
     * @return the result, or {@code null} when an operand is missing or a division by zero occurs
     */
    @Nullable
    public BigDecimal evaluate(Map<String, BigDecimal> valuesByCode) {
        return root.evaluate(valuesByCode);
    }

    private interface Node {
        @Nullable
        BigDecimal evaluate(Map<String, BigDecimal> values);
    }

    private record Binary(char operator, Node left, Node right) implements Node {
        @Override
        @Nullable
        public BigDecimal evaluate(Map<String, BigDecimal> values) {
            BigDecimal a = left.evaluate(values);
            BigDecimal b = right.evaluate(values);
            if (a == null || b == null) {
                return null;
            }
            return switch (operator) {
                case '+' -> a.add(b);
                case '-' -> a.subtract(b);
                case '*' -> a.multiply(b);
                default -> b.signum() == 0 ? null : a.divide(b, MathContext.DECIMAL64);
            };
        }
    }

    private static final class Parser {
        private final String text;
        private final Set<String> codes = new LinkedHashSet<>();
        private int position;

        Parser(String text) {
            this.text = text;
        }

        Node parseExpression() {
            Node node = parseTerm();
            while (peek() == '+' || peek() == '-') {
                char operator = text.charAt(position++);
                node = new Binary(operator, node, parseTerm());
            }
            return node;
        }

        void expectEnd() {
            if (peek() != 0) {
                throw error();
            }
        }

        private Node parseTerm() {
            Node node = parseFactor();
            while (peek() == '*' || peek() == '/') {
                char operator = text.charAt(position++);
                node = new Binary(operator, node, parseFactor());
            }
            return node;
        }

        private Node parseFactor() {
            char next = peek();
            if (next == '-') {
                position++;
                Node operand = parseFactor();
                return values -> {
                    BigDecimal value = operand.evaluate(values);
                    return value == null ? null : value.negate();
                };
            }
            if (next == '(') {
                position++;
                Node inner = parseExpression();
                if (peek() != ')') {
                    throw error();
                }
                position++;
                return inner;
            }
            if (next == '{') {
                int end = text.indexOf('}', position);
                if (end < 0) {
                    throw error();
                }
                String code = text.substring(position + 1, end).trim();
                if (!code.matches("[A-Z0-9_]+")) {
                    throw error();
                }
                position = end + 1;
                codes.add(code);
                return values -> values.get(code);
            }
            int start = position;
            while (position < text.length() && (Character.isDigit(text.charAt(position)) || text.charAt(position) == '.')) {
                position++;
            }
            if (start == position) {
                throw error();
            }
            try {
                BigDecimal number = new BigDecimal(text.substring(start, position));
                return values -> number;
            } catch (NumberFormatException e) {
                position = start;
                throw error();
            }
        }

        private char peek() {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
                position++;
            }
            return position < text.length() ? text.charAt(position) : 0;
        }

        private FormulaSyntaxException error() {
            return new FormulaSyntaxException(position + 1);
        }
    }
}
