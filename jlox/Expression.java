package jlox;
import jlox.common.Token;

public abstract class Expression {

    public interface Visitor<T> {
        T visitLiteralExpression(Literal expression);

        T visitGroupingExpression(Grouping expression);

        T visitBinaryExpression(Binary expression);

        T visitLogicalExpression(Logical Expression);

        T visitUnaryExpression(Unary expression);

        T visitTernaryExpression(Ternary expTernary);

        T visitVariableExpression(Variable expression);

        T visitAssignmentExpression(Assignment expression);
    }

    public static class Literal extends Expression {

        public final Object value;
        final Literal.Types type;

        public static enum Types {
            BOOL,
            NUMERIC,
            STRING,
            NONE,
        }

        public Literal(Object value, Literal.Types type) {
            this.value = value;
            this.type = type;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitLiteralExpression(this);
        }
    }

    public static class Grouping extends Expression {

        public final Expression inside;

        public Grouping(Expression insideExpression) {
            this.inside = insideExpression;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitGroupingExpression(this);
        }
    }

    public static class Assignment extends Expression {
        final Token leftHand;
        final Expression rightHand;

        public Assignment(Token leftHand, Expression rightHand) {
            this.leftHand = leftHand;
            this.rightHand = rightHand;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitAssignmentExpression(this);
        }
    }

    public static class Ternary extends Expression {

        public final Expression left;
        public final Expression middle;
        public final Expression right;
        public final Token firstOperator;
        public final Token secondOperator;

        public Ternary(
            Expression left,
            Token firstOperator,
            Expression middle,
            Token secondOperator,
            Expression right
        ) {
            this.left = left;
            this.firstOperator = firstOperator;
            this.middle = middle;
            this.secondOperator = secondOperator;
            this.right = right;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitTernaryExpression(this);
        }
    }

    public static class Binary extends Expression {

        public final Expression left;
        public final Token operator;
        public final Expression right;

        public Binary(Expression left, Token operator, Expression right) {
            this.left = left;
            this.operator = operator;
            this.right = right;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitBinaryExpression(this);
        }
    }

    public static class Logical extends Expression {

        Expression left, right;
        Token operator;

        public Logical(Expression left, Token operator, Expression right) {
            this.left = left;
            this.operator = operator;
            this.right = right;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitLogicalExpression(this);
        }
    }

    public static class Unary extends Expression {

        public final Token operator;
        public final Expression right;
        
        public Unary(Token operator, Expression right) {
            this.operator = operator;
            
            this.right = right;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitUnaryExpression(this);
        }
    }

    public static class Variable extends Expression {
		final Token name;

		public Variable(Token name) {
			this.name = name;
		}

		@Override
        public <T>
		T accept(Visitor<T> visitor) {
			return visitor.visitVariableExpression(this);
		}
	}

    public static class FunctionCall extends Expression {
        final Expression callee;
        final Expression[] arguments;

        public FunctionCall(Expression callee, Expression[] arguments) {
            this.callee = callee;
            this.arguments = arguments;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return null;
        }
    }
    public abstract <T> T accept(Visitor<T> visitor);
}
