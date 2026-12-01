package jlox.exceptions;

public class ThrowValue extends RuntimeException{
    public final Object value;
    public ThrowValue(Object value) {
        super();
        this.value = value;
    }

    public static void next(Object value) {
        throw new ThrowValue(value);
    }
}
