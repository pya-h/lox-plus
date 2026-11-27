package jlox;

public interface Procedure {
    public int arity();

    public Object call(Interpretter interpretter, Object[] arguments);

    public String toString();

    public default Boolean argumentsCountMatch(int count) {
        return this.arity() < 0 || count == this.arity();
    }
}
