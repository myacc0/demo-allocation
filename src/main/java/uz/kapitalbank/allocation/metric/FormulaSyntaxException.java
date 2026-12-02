package uz.kapitalbank.allocation.metric;

/**
 * Formula text cannot be parsed.
 */
public class FormulaSyntaxException extends RuntimeException {

    private final int position;

    /**
     * @param position 1-based position of the first unexpected character
     */
    public FormulaSyntaxException(int position) {
        super("Formula syntax error at position " + position);
        this.position = position;
    }

    public int getPosition() {
        return position;
    }
}
