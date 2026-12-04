package jlox;

import jlox.common.*;
import jlox.exceptions.*;
import static jlox.common.TokenType.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Interpreter implements Expression.Visitor<Object>, Statement.Visitor<Void> {
    private final Context globalContext = new Context();
    private Context currentScopeContext = globalContext;
    private boolean inREPLMode = false;
    private final ArrayList<Statement.JumpStatement> jumps = new ArrayList<>(); // TODO: Im not sure if this is necessary?

    public Interpreter() {
        NativeFunctions.register(this.globalContext);
    }

    public void setREPLMode(boolean value) {
        this.inREPLMode = value;
    }

    public Object evaluate(Expression exp) {
        return exp.accept(this);
    }

    public boolean execute(Statement stmt) {
        if (this.checkShouldJump(stmt)) {
            return false;
        }
        stmt.accept(this);
        return true;
    }

    public boolean execute(Statement stmt, boolean _setToIgnoreJumpCheck) {
        stmt.accept(this);
        return true;
    }

    public void interpret(List<Statement> statements) {
        try {
            for (Statement stmt : statements) {
                if (!this.execute(stmt))
                    break;
            }
        } catch (RuntimeError err) {
            Lox.panicAtRuntime(err);
        }
    }

    private boolean checkShouldJump(Statement stmt) {
        if (!this.jumps.isEmpty()) {
            return true;
        }
        if (stmt instanceof Statement.JumpStatement) {
            this.jumps.add((Statement.JumpStatement) stmt);
            return true;
        }
        return false;
    }

    private boolean hasBlockJumpedOut() {
        if (this.jumps.isEmpty()) {
            return false;
        }
        return this.jumps.remove(this.jumps.size()-1).isJumpOut;
    }

    public void executeBlock(Statement.BlockStatement block, Context blockScopeCtx) {
        final Context previousContext = this.currentScopeContext;

        try {
            this.currentScopeContext = blockScopeCtx;
            for (Statement stmt : block.statements) {
                if (!this.execute(stmt))
                    break;
            }
        } finally {
            this.currentScopeContext = previousContext;
        }
    }

    public boolean toBoolean(Expression exp) {
        return this.toBoolean(this.evaluate(exp));
    }

    public boolean toBoolean(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean) {
            return (boolean) value;
        }
        if (value instanceof Double) {
            return ((double) value) != 0.0;
        }
        return true;
    }

    public double toNumberChecked(Token parentOperation, Expression exp) {
        final Object value = this.evaluate(exp);
        if (!(value instanceof Double)) {
            throw new RuntimeError(parentOperation, "Operation requires numeric operands!");
        }
        return (double) value;
    }

    public static String numericObjectToString(Object num) {
        double dblVal = (double) num;
        int intVal = (int) dblVal;
        if (dblVal != intVal) {
            return String.valueOf(dblVal);
        }
        return String.valueOf(intVal);
    }

    public static String stringify(Object value) {
        if (value == null) {
            return "nil";
        }
        if (value instanceof Double) {
            return numericObjectToString(value);
        }
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Boolean) {
            return (boolean) value ? "T" : "F";
        }
        return value.toString();
    }

    public static String stringify(Object value, boolean useTypeIdentifiers) {
        if(useTypeIdentifiers && value instanceof String) {
            return String.format("'%s'", value);
        }
        return stringify(value);
    }

    public boolean areEqual(Expression first, Expression second) {
        final Object obj1st = this.evaluate(first),
                obj2nd = this.evaluate(second);
        if (obj1st == null) {
            return obj2nd == null;
        }
        return obj1st.equals(obj2nd);
    }

    private void checkOperandsAreNumeric(final Token operator, Object... operands) {
        checkOperandsAreNumeric(
                operator,
                "Operation requires numeric operand" + (operands.length > 1 ? "s." : "."),
                operands);
    }

    private void checkOperandsAreNumeric(final Token operator, String message, Object... operands) {
        for (Object operand : operands) {
            if (!(operand instanceof Double))
                throw new RuntimeError(operator, message);
        }
    }

    private static String multiplyStringChecked(final Token operation, String str, Object otherOperand) {
        if (otherOperand instanceof Double) {
            double dblOperand = (double) otherOperand;
            int multiplicationCount = (int) dblOperand;
            if (multiplicationCount >= 0 && multiplicationCount == dblOperand) {
                StringBuilder result = new StringBuilder();
                for (; multiplicationCount > 0; multiplicationCount--, result.append(str))
                    ;
                return result.toString();
            }
        }
        throw new RuntimeError(operation, "Strings can only be multiplied by positive Integers!");
    }

    public static ComparisonResult compareStrings(final String left, final String right) {
        int iDiff = 0;
        final int minLength = Math.min(left.length(), right.length());
        for (; iDiff < minLength && left.charAt(iDiff) == right.charAt(iDiff); iDiff++)
            ;
        if (iDiff < minLength) {
            // difference character found
            return left.charAt(iDiff) < right.charAt(iDiff) ? ComparisonResult.SMALLER : ComparisonResult.LARGER;
        }

        return left.length() < right.length()
                ? ComparisonResult.SMALLER
                : (left.length() > right.length() ? ComparisonResult.LARGER : ComparisonResult.EQUAL);
    }

    private static boolean handleLogicalOperatorOnString(
            final Token operation,
            final String str,
            Object other,
            ComparisonResult desiredResult) {
        final boolean orEqual = desiredResult != ComparisonResult.EQUAL && operation.lexeme.indexOf('=') > 0;
        if (other instanceof String) {
            final ComparisonResult compareResult = compareStrings(str, (String) other);
            return compareResult == desiredResult || (orEqual && compareResult == ComparisonResult.EQUAL);
        }
        if (other instanceof Double) {
            double dblOther = (double) other;
            if ((orEqual || desiredResult == ComparisonResult.EQUAL) && dblOther == str.length()) {
                return true;
            }
            return desiredResult == ComparisonResult.SMALLER ? str.length() < dblOther : str.length() > dblOther;
        }
        throw new RuntimeError(
                operation,
                "Strings can only be compared with another String or length-compared with a number.");
    }

    @Override
    public Object visitLiteralExpression(Expression.Literal expression) {
        return expression.value;
    }

    @Override
    public Object visitGroupingExpression(Expression.Grouping expression) {
        return this.evaluate(expression.inside);
    }

    @Override
    public Object visitUnaryExpression(Expression.Unary expression) {
        if (expression.operator.type == BANG) {
            return !this.toBoolean(expression.right);
        }
        final Object right = this.evaluate(expression.right);
        switch (expression.operator.type) {
            case MINUS:
                checkOperandsAreNumeric(expression.operator, right);
                return -(double) right; // TODO: Maybe add strToNumber for +/-?
            case PLUS:
                checkOperandsAreNumeric(expression.operator, right);
                return (double) right;
            case TILDE:
                checkOperandsAreNumeric(expression.operator, right);
                return -(double) right - 1.0;
            default:
                break;
        }
        return null;
    }

    @Override
    public Object visitVariableExpression(Expression.Variable expression) {
        return this.currentScopeContext.get(expression.name);
    }

    private static String concatenateToStringOrNumber(
            final Token operation,
            final String str,
            Object other,
            boolean reversed) {
        if (other == null) {
            throw new RuntimeError(operation, "Invalid concatenating of a String && Nothing!");
        }
        if (reversed) {
            return (other instanceof Double ? numericObjectToString(other) : other.toString()) + str;
        }
        return str + (other instanceof Double ? numericObjectToString(other) : other.toString());
    }

    @Override
    public Object visitBinaryExpression(Expression.Binary expression) {
        switch (expression.operator.type) {
            // Numeric (or sometimes String) Operations
            case PLUS: {
                final Object left = this.evaluate(expression.left),
                        right = this.evaluate(expression.right);
                if (left instanceof String) {
                    return concatenateToStringOrNumber(expression.operator, (String) left, right, false);
                }
                if (right instanceof String) {
                    return concatenateToStringOrNumber(expression.operator, (String) right, left, true);
                }
                this.checkOperandsAreNumeric(
                        expression.operator,
                        "Addition accepts operands of type Number or String only!",
                        left,
                        right);
                return (double) left + (double) right;
            }
            case MINUS: {
                final Object left = this.evaluate(expression.left),
                        right = this.evaluate(expression.right);
                if (left instanceof String && right instanceof String) {
                    return ((String) left).replaceAll((String) right, "");
                }
                this.checkOperandsAreNumeric(
                        expression.operator,
                        "Subtraction requires that operands be both Numeric or String!",
                        left,
                        right);
                return (double) left - (double) right;
            }
            case STAR: {
                final Object left = this.evaluate(expression.left),
                        right = this.evaluate(expression.right);
                if (left instanceof String) {
                    return multiplyStringChecked(expression.operator, (String) left, right);
                }
                if (right instanceof String) {
                    return multiplyStringChecked(expression.operator, (String) right, left);
                }
                this.checkOperandsAreNumeric(
                        expression.operator,
                        "Multiplication is only allowed on a Number by another Number or String!",
                        left,
                        right);

                return (double) left * (double) right;
            }
            case PERCENTAGE:
            case FORTH_SLASH: {
                final double right = this.toNumberChecked(expression.operator, expression.right);
                if (right == 0) {
                    throw new RuntimeError(expression.operator, "Division By Zero happenned!");
                }
                return expression.operator.type == FORTH_SLASH
                        ? this.toNumberChecked(expression.operator, expression.left) / right
                        : this.toNumberChecked(expression.operator, expression.left) % right;
            }
            // Logical
            case GREATER_EQUAL:
            case GREATER: {
                final Object left = this.evaluate(expression.left),
                        right = this.evaluate(expression.right);
                if (left instanceof String) {
                    return handleLogicalOperatorOnString(
                            expression.operator,
                            (String) left,
                            right,
                            ComparisonResult.LARGER);
                }
                if (right instanceof String) {
                    return handleLogicalOperatorOnString(
                            expression.operator,
                            (String) right,
                            left,
                            ComparisonResult.SMALLER);
                }
                this.checkOperandsAreNumeric(
                        expression.operator,
                        "Operation only accepts operands of type Number or String only!",
                        left,
                        right);
                return expression.operator.type == GREATER_EQUAL
                        ? (double) left >= (double) right
                        : (double) left > (double) right;
            }
            case LESS_EQUAL:
            case LESS: {
                final Object left = this.evaluate(expression.left),
                        right = this.evaluate(expression.right);
                if (left instanceof String) {
                    return handleLogicalOperatorOnString(
                            expression.operator,
                            (String) left,
                            right,
                            ComparisonResult.SMALLER);
                }
                if (right instanceof String) {
                    return handleLogicalOperatorOnString(
                            expression.operator,
                            (String) right,
                            left,
                            ComparisonResult.LARGER);
                }
                this.checkOperandsAreNumeric(
                        expression.operator,
                        "Operation only accepts operands of type Number or String only!",
                        left,
                        right);
                return expression.operator.type == LESS_EQUAL
                        ? (double) left <= (double) right
                        : (double) left < (double) right;
            }
            case EQUAL_EQUAL:
                return this.areEqual(expression.left, expression.right);
            case BANG_EQUAL:
                return !this.areEqual(expression.left, expression.right);
            default:
                break;
        }
        return null;
    }

    @Override
    public Object visitTernaryExpression(Expression.Ternary expression) {
        if (expression.firstOperator.type == QUESTION) {
            // NOTE: This may change in the future ...
            if (expression.secondOperator == null || expression.secondOperator.type != BANG) {
                throw new RuntimeError(expression.firstOperator, "Invalid ternary expression!");
            }
            return this.toBoolean(expression.left) ? this.evaluate(expression.middle) : this.evaluate(expression.right);
        }
        return null;
    }

    @SuppressWarnings("incomplete-switch")
    @Override
    public Object visitLogicalExpression(Expression.Logical expression) {
        final Object left = this.evaluate(expression.left);
        final boolean leftIsTrue = this.toBoolean(left);
        switch (expression.operator.type) {
            case OR:
                if (leftIsTrue) {
                    return left;
                }
                break;
            case AND:
                if (!leftIsTrue) {
                    return left;
                }
                break;
            case NAND:
                if (!leftIsTrue) {
                    return true;
                }
                return !this.toBoolean(expression.right);
            case XOR:
                if (leftIsTrue) {
                    return !this.toBoolean(expression.right) ? left : false;
                }
                break;
        }
        return this.evaluate(expression.right);
    }

    @Override
    public Object visitAssignmentExpression(Expression.Assignment expression) {
        final Object rValue = this.evaluate(expression.rightHand);
        this.currentScopeContext.assign(expression.leftHand, rValue);
        return rValue;
    }

    @Override
    public Object visitProcedureCallExpression(Expression.ProcedureCall expression) {
        final Object callee = this.evaluate(expression.callee);
        if(!(callee instanceof Procedure)) {
            final Token ident = expression.callee.getIdentifier();
            throw new RuntimeError(ident, (ident != null ? ident.lexeme : "nil") + " is not callable; Only functions and methods can be call!");
        }
        final Procedure proc = (Procedure) this.evaluate(expression.callee);
        if(!proc.argumentsCountMatch(expression.arguments.length)) {
            final Token ident = expression.callee.getIdentifier();
            throw new RuntimeError(ident, ident.lexeme + " requires " + proc.arity() + " arguments, but got " + expression.arguments.length);
        }
        return proc.call(this, Arrays.stream(expression.arguments).map(this::evaluate).toArray());
    }

    @Override
    public Function visitAnonymousProcedureDeclaration(Expression.AnonymousProcedureDeclaration expression) {
        final Token tempProcedureName = new Token(IDENTIFIER, "___temp_anonymous__", null, expression.getIdentifier().line);
        final Function proc = new Function(expression.getIdentifier(), expression.parameters, expression.body, this.currentScopeContext);
        this.currentScopeContext.define(tempProcedureName, proc);
        return proc;
    }

    @Override
    public Void visitExpressionStatement(Statement.ExpressionStatement stmt) {
        final Object value = this.evaluate(stmt.expression);
        if (this.inREPLMode && value != null) { // TODO: Could this be improved? First a logical rule should be defined...
            System.out.println(stringify(value, true));
        }
        return null;
    }

    @Override
    public Void visitVariableStatement(Statement.VariableStatement stmt) {
        final Object value = this.evaluate(stmt.expression);
        this.currentScopeContext.define(stmt.name, value);
        return null;
    }

    @Override
    public Void visitBlockStatement(Statement.BlockStatement block) {
        this.executeBlock(block, new Context(this.currentScopeContext));
        return null;
    }

    @Override
    public Void visitIfStatement(Statement.IfStatement stmt) {
        if (this.toBoolean(stmt.condition)) {
            this.execute(stmt.thenBranch);
            stmt.thenBranch.accept(this);
        } else if (stmt.elseBranch != null) {
            this.execute(stmt.elseBranch);
        }
        return null;
    }

    @Override
    public Void visitLoopStatement(Statement.LoopStatement loop) {
        boolean lastConditionEvaluation = (loop.condition == null || this.toBoolean(loop.condition));
        if (lastConditionEvaluation) {
            while (lastConditionEvaluation) {
                this.execute(loop.body);
                lastConditionEvaluation = !this.hasBlockJumpedOut()
                        && (loop.identifiedStep == null || this.execute(loop.identifiedStep, true))
                        && (loop.condition == null || this.toBoolean(loop.condition));
            }
        } else if (loop.backwardBody != null) {
            do {
                this.execute(loop.backwardBody);
                lastConditionEvaluation = !this.hasBlockJumpedOut()
                        && (loop.identifiedBackwardStep == null || this.execute(loop.identifiedBackwardStep, true))
                        && !this.toBoolean(loop.condition); // loop condition can not be null, because the backward only
                                                           // happens when loop condition is false!
            } while (lastConditionEvaluation);
        }

        return null;
    }

    @Override
    public Void visitFunctionDeclarationStatement(Statement.FunctionDeclarationStatement statement) {
        this.currentScopeContext.define(statement.name, new Function(statement, this.currentScopeContext));
        return null;
    }

    @Override
    public Void visitReturnStatement(Statement.ReturnStatement statement) {
        ThrowValue.next(this.evaluate(statement.expression));
        return null;
    }
}
