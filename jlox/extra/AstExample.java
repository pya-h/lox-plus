package jlox.extra;

import jlox.Expression;
import jlox.common.Token;
import jlox.common.TokenType;
import jlox.tools.AstPrinter;

public class AstExample {

    public static void main(String[] args) {
        AstPrinter printer = new AstPrinter();
        // Example usage
        Expression expr = new Expression.Binary(
            new Expression.Unary(new Token(TokenType.MINUS, "-", null, 1), new Expression.Literal(123, Expression.Literal.Types.NUMERIC)),
            new Token(TokenType.STAR, "*", null, 1),
            new Expression.Grouping(new Expression.Literal(45.67, Expression.Literal.Types.NUMERIC))
        );
        System.out.println(printer.print(expr));
    }
}
