package jlox.tools;

import jlox.Expression;

public class AstPrinter implements Expression.Visitor<String> {

    public String print(Expression expression) {
        return expression.accept(this);
    }

    @Override
    public String visitLiteralExpression(Expression.Literal expr) {
        if (expr.value == null) {
            return "nil";
        }
        return expr.value.toString();
    }

    @Override
    public String visitUnaryExpression(Expression.Unary expr) {
        return wrapExpression(expr.operator.lexeme, expr.right);
    }

    @Override
    public String visitBinaryExpression(Expression.Binary expr) {
        return wrapExpression(expr.operator.lexeme, expr.left, expr.right);
    }

    @Override
    public String visitLogicalExpression(Expression.Logical Expression) {
        return "";
    }

    @Override
    public String visitGroupingExpression(Expression.Grouping expr) {
        return wrapExpression("Group", expr.inside);
    }

    public String wrapExpression(String operatorName, Expression... exprs) {
        StringBuilder builder = new StringBuilder();
        builder.append("(").append(operatorName);
        for (Expression x : exprs) {
            builder.append(" ");
            builder.append(x.accept(this));
        }
        return builder.append(")").toString();
    }

    @Override
    public String visitTernaryExpression(Expression.Ternary expr) {
        StringBuilder builder = new StringBuilder();
        builder.append("(").append(expr.firstOperator.lexeme + expr.secondOperator.lexeme);
        Expression[] operands = { expr.left, expr.middle, expr.right };
        for (Expression x : operands) {
            builder.append(" ");
            builder.append(x.accept(this));
        }
        return builder.append(")").toString();
    }

    @Override
    public String visitVariableExpression(Expression.Variable expression) {
        return "";
    }

    @Override
    public String visitAssignmentExpression(Expression.Assignment expression) {
        return "";
    }

    @Override
    public String visitProcedureCallExpression(Expression.ProcedureCall expression) {
        return "";
    }

    @Override
    public String visitAnonymousProcedureDeclaration(Expression.AnonymousProcedureDeclaration expression) {
        return "";
    }
}
