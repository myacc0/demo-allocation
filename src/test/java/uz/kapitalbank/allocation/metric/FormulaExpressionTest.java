package uz.kapitalbank.allocation.metric;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FormulaExpressionTest {

    static final Map<String, BigDecimal> VALUES = Map.of(
            "A", new BigDecimal("10"), "B", new BigDecimal("4"), "ZERO", BigDecimal.ZERO);

    @Test
    void respectsPrecedenceAndParentheses() {
        assertThat(FormulaExpression.parse("{A} + {B} * 2").evaluate(VALUES)).isEqualByComparingTo("18");
        assertThat(FormulaExpression.parse("({A} + {B}) * 2").evaluate(VALUES)).isEqualByComparingTo("28");
        assertThat(FormulaExpression.parse("-{A} / {B} * 100").evaluate(VALUES)).isEqualByComparingTo("-250");
    }

    @Test
    void collectsMetricCodes() {
        assertThat(FormulaExpression.parse("{A} / ({B} + {A})").metricCodes()).containsExactly("A", "B");
    }

    @Test
    void divisionByZeroGivesNoValue() {
        assertThat(FormulaExpression.parse("{A} / {ZERO}").evaluate(VALUES)).isNull();
    }

    @Test
    void missingOperandGivesNoValue() {
        assertThat(FormulaExpression.parse("{A} + {MISSING}").evaluate(VALUES)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{A} +", "{a}", "{A} {B}", "({A}", "{A} ^ 2", "1..2"})
    void invalidTextIsRejected(String text) {
        assertThatThrownBy(() -> FormulaExpression.parse(text)).isInstanceOf(FormulaSyntaxException.class);
    }
}
