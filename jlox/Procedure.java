package jlox;

public interface Procedure {
    int arity();

    Object call(Interpreter interpreter, Object[] arguments);

    String toString();

    default Boolean argumentsCountMatch(int count) {
        return this.arity() < 0 || count == this.arity();
    }

    enum Kinds {
        FUNCTION,
        METHOD;

        public String toString() {
            switch(this) {
                case FUNCTION:
                    return "function";
                case METHOD:
                    return "method";
                default:
                    return "unknown!";
            }
        }
    }
}