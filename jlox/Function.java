package jlox;

import jlox.common.Token;

import java.util.List;

public class Function implements jlox.Procedure {
    private Statement.FunctionDeclarationStatement definition;
    public Function(Token name, List<Token> parameters, Statement.BlockStatement body) {
        this.definition = new Statement.FunctionDeclarationStatement(name, parameters, body);
    }

    public Function(Statement.FunctionDeclarationStatement definition) {
        this.definition = definition;
    }

    @Override
    public int arity() {
        return this.definition.parameters.size(); // TODO: handle infinite arguments case
    }

    @Override
    public Object call(Interpreter interpreter, Object[] arguments) {
        final Context localContext = new Context(interpreter.getCurrentScopeContext());
        for(int i = 0; i < arguments.length; i++) {
            localContext.define(this.definition.parameters.get(i).lexeme, arguments[i]);
        }
        interpreter.executeBlock(this.definition.body, localContext);
        return null; // TODO: Implement return statement
    }

    @Override
    public Boolean argumentsCountMatch(int count) {
        return jlox.Procedure.super.argumentsCountMatch(count);
    }

    @Override
    public String toString() {
        StringBuilder definition = new StringBuilder("\"<function> \" + this.name + \"(");
        if(!this.definition.parameters.isEmpty()) {
            definition.append(this.definition.parameters.get(0).lexeme);
            for(final Token param: this.definition.parameters) {
                definition.append(", ");
                definition.append(param.lexeme);
            }
        }
        definition.append(")\";");
        return definition.toString();
    }
}