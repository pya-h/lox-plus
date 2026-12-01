package jlox;

import jlox.common.Token;

import java.util.List;

public class Function implements jlox.Procedure {
    public Token name;
    public List<Token> parameters;

    @Override
    public int arity() {
        return this.parameters.size(); // TODO: handle infinite arguments case
    }

    @Override
    public Object call(Interpreter interpreter, Object[] arguments) {
        return null;
    }

    @Override
    public Boolean argumentsCountMatch(int count) {
        return jlox.Procedure.super.argumentsCountMatch(count);
    }
}