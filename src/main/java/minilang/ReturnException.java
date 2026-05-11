package minilang;

public final class ReturnException extends RuntimeException {
    public final Object value;

    public ReturnException(final Object value) {
        super(null, null, true, false);
        this.value = value;
    }
}
