package jlox;

public interface Procedure {
    public int arity();

    public Object call(Interpretter interpretter, Expression[] arguments);

    public String toString();
}
