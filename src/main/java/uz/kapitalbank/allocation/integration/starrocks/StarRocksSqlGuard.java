package uz.kapitalbank.allocation.integration.starrocks;

import org.jspecify.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * Lets through only a single {@code SELECT} or {@code WITH ... SELECT} statement in the StarRocks dialect.
 * <p>
 * The check looks at the query code with comments, literals and quoted identifiers removed, and it removes them
 * the way StarRocks reads them: {@code --} and {@code /* *}{@code /} are comments, {@code #} is not;
 * a backslash escapes the next character in {@code '...'} and {@code "..."}; a doubled quote stands for itself.
 * When the two disagree, the check must see more code than the server, never less: a statement it took for a
 * literal could then run.
 */
final class StarRocksSqlGuard {

    static final String SELECT_ONLY = "selectOnly";
    static final String SINGLE_STATEMENT = "singleStatement";

    private static final Pattern READ_ONLY_START = Pattern.compile("^\\s*(select|with)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(insert|update|delete|merge|drop|alter|create|truncate|grant|revoke|call|into|copy|lock|set|do"
                    + "|export|load|submit|kill|outfile)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern STATEMENT_SEPARATOR = Pattern.compile(";\\s*\\S");

    private StarRocksSqlGuard() {
    }

    /**
     * @return message key of the rule the query breaks, or {@code null} when it is a single read-only statement
     */
    @Nullable
    static String violation(@Nullable String sql) {
        String code = sql == null ? "" : codeOnly(sql);
        if (!READ_ONLY_START.matcher(code).find() || FORBIDDEN.matcher(code).find()) {
            return SELECT_ONLY;
        }
        if (STATEMENT_SEPARATOR.matcher(code).find()) {
            return SINGLE_STATEMENT;
        }
        return null;
    }

    /**
     * Replaces every comment, literal and quoted identifier with a space. An unterminated one is kept as code.
     */
    static String codeOnly(String sql) {
        StringBuilder code = new StringBuilder(sql.length());
        int length = sql.length();
        int i = 0;
        while (i < length) {
            char c = sql.charAt(i);
            char next = i + 1 < length ? sql.charAt(i + 1) : 0;
            int end;
            if (c == '-' && next == '-') {
                int lineEnd = sql.indexOf('\n', i);
                end = lineEnd < 0 ? length : lineEnd;
            } else if (c == '/' && next == '*') {
                int close = sql.indexOf("*/", i + 2);
                end = close < 0 ? -1 : close + 2;
            } else if (c == '\'' || c == '"') {
                end = quotedEnd(sql, i, c, true);
            } else if (c == '`') {
                end = quotedEnd(sql, i, c, false);
            } else {
                code.append(c);
                i++;
                continue;
            }
            if (end < 0) {
                code.append(sql, i, length);
                break;
            }
            code.append(' ');
            i = end;
        }
        return code.toString();
    }

    /**
     * @return index right after the closing quote, or {@code -1} when the quote is not closed
     */
    private static int quotedEnd(String sql, int start, char quote, boolean backslashEscapes) {
        int i = start + 1;
        while (i < sql.length()) {
            char c = sql.charAt(i);
            if (backslashEscapes && c == '\\') {
                i += 2;
            } else if (c == quote) {
                if (i + 1 < sql.length() && sql.charAt(i + 1) == quote) {
                    i += 2;
                } else {
                    return i + 1;
                }
            } else {
                i++;
            }
        }
        return -1;
    }
}
