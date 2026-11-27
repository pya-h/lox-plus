package jlox;

public interface Procedure {
    public int arity();

    public Object call(Interpreter interpreter, Object[] arguments);

    public String toString();

    public default Boolean argumentsCountMatch(int count) {
        return this.arity() < 0 || count == this.arity();
    }
}
