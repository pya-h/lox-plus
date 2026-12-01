package jlox;

import jlox.common.Token;
import jlox.exceptions.ThrowValue;

import java.util.List;

public class Function implements jlox.Procedure {
    private final Statement.FunctionDeclarationStatement definition;
    private final Context parentContext;
    public Function(Token name, List<Token> parameters, Statement.BlockStatement body, Context parentContext) {
        this.definition = new Statement.FunctionDeclarationStatement(name, parameters, body);
        this.parentContext = parentContext;
    }

    public Function(Statement.FunctionDeclarationStatement definition, Context parentContext) {
        this.definition = definition;
        this.parentContext = parentContext;
    }

    @Override
    public int arity() {
        return this.definition.parameters.size(); // TODO: handle infinite arguments case
    }

    @Override
    public Object call(Interpreter interpreter, Object[] arguments) {
        final Context localContext = new Context(this.parentContext);
        for(int i = 0; i < arguments.length; i++) {
            localContext.define(this.definition.parameters.get(i).lexeme, arguments[i]);
        }
        try {
            interpreter.executeBlock(this.definition.body, localContext);
        } catch(ThrowValue obj) {
            return obj.value;
        }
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