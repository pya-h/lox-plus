package jlox;

import jlox.common.TokenType;
import static jlox.common.TokenType.*;
import jlox.common.Token;
import jlox.common.Constants;
import jlox.exceptions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class Parser {

    private final List<Token> tokens;
    private int position = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    private Token currentToken() {
        if (this.tokens.size() > this.position) {
            return this.tokens.get(this.position);
        }
        return null;
    }

    private Token previousToken() {
        if(this.position == 0) {
            return null;
        }
        return this.tokens.get(this.position - 1);
    }

    private Token takeItAndGo() {
        Token token = this.currentToken();
        this.position++;
        return token;
    }

    private ParseError error(Token token, String message) {
        ParseError err = new ParseError(message);
        Lox.error(token, err);
        return err;
    }

    private boolean matches(TokenType... types) {
        final Token token = this.currentToken();
        if (token == null)
            return false;

        for (TokenType tokenType : types) {
            if (tokenType == token.type) {
                this.position++;
                return true;
            }
        }
        return false;
    }

    private Expression extractSingleStatementExpression() {
        Expression value = expression();
        this.expect(SEMICOLON, "Missing semicolon!");
        return value;
    }

    private Statement variableDefinitionStatement() {
        final Token variableName = this.expect(IDENTIFIER, "Missing variable name!");
        this.expect(EQUAL, "Uninitialized variables are not allowed.");
        return new Statement.VariableStatement(variableName, this.extractSingleStatementExpression());
    }

    private Statement ifStatement() {
        return new Statement.IfStatement(this.expression(), this.statement(),
                this.matches(ELSE) ? this.statement() : null);
    }

    private Statement loopStatement() {
        return new Statement.LoopStatement(this.expression(), this.statement(),
                this.matches(BACKWARD) ? this.statement() : null);
    }

    private Statement jumpStatement() {
        if (this.matches(JUMP_TYPE_OUT)) {
            this.expect(SEMICOLON, "Missing ';'!");
            return new Statement.JumpStatement(true);
        }
        if (this.matches(JUMP_TYPE_NEXT)) {
            this.expect(SEMICOLON, "Missing ';'!");
            return new Statement.JumpStatement();
        }
        throw this.error(this.tokens.get(this.position - 1), "Jump type not specified!");
    }

    private Statement forStatement() {
        // Done by Desugaring
        final Statement initializer = this.matches(SEMICOLON) ? null
                : this.matches(LX) ? this.variableDefinitionStatement() : this.expressionStatement();
        final Expression conditionExp = this.checkTokenIsNot(SEMICOLON) ? this.expression() : null;
        this.expect(SEMICOLON, "Expect `;` after for conditions!");
        final Expression loopStepExp = this.checkTokenIsNot(LEFT_BRACE) ? this.expression() : null;

        final Statement loopInitialBody = this.statement();
        Statement backwardBody = null;
        Expression backwardStepExp = null;
        if (this.matches(BACKWARD)) {
            backwardStepExp = this.checkTokenIsNot(LEFT_BRACE) ? this.expression() : null;
            backwardBody = this.statement();
        }

        final Statement.LoopStatement loop = new Statement.LoopStatement(
                conditionExp,
                loopInitialBody,
                backwardBody,
                loopStepExp != null ? new Statement.ExpressionStatement(loopStepExp) : null,
                backwardStepExp != null ? new Statement.ExpressionStatement(backwardStepExp) : null);
        return initializer == null ? loop : Statement.BlockStatement.of(initializer, loop);
    }

    private Statement expressionStatement() {
        return new Statement.ExpressionStatement(this.extractSingleStatementExpression());
    }

    private Statement.BlockStatement nextBlock() {
        List<Statement> stmts = new ArrayList<>();
        while (this.checkTokenIsNot(EOF, RIGHT_BRACE)) {
            stmts.add(this.declerationOrStatement());
        }
        this.expect(RIGHT_BRACE, "Block not closed properly!");
        return new Statement.BlockStatement(stmts);
    }

    private List<Token> procedureDeclaration(Procedure.Kinds kind, boolean isInsideStatement) {
        if(isInsideStatement) {
            this.expect(LEFT_PAREN, "Missing " + kind + " parameters: Syntax: fx [name](parameters) { ... } !");
        } else {
            this.expect(
                LEFT_BRACE, "Missing " + kind + " parameters: Syntax: fx(parameters) { ... } !",
                IDENTIFIER, "Can not define a Named " + kind + " inside expressions!"
            );
        }
        List<Token> params = new ArrayList<>();
        Token paramPassingTheLimit = null;
        if(!this.matches(RIGHT_PAREN)) {
            do {
                final Token curr = this.expect(IDENTIFIER, "Invalid parameter name in " + kind + " definition!");
                if(params.size() == Constants.MAX_PARAM_COUNT) {
                    paramPassingTheLimit = curr;
                }
                params.add(curr);
            } while(this.matches(COMMA));
            if(paramPassingTheLimit != null) {
                this.error(
                        paramPassingTheLimit,
                        "Functions can not have more than " + Constants.MAX_PARAM_COUNT + " parameter!"); // Not thrown by intention
            }
            this.expect(RIGHT_PAREN, "Missing ')' after " + kind + " parameters declaration: Syntax: fx name(parameters) { ... } !");
        }
        // The next expect is because, always right after this parsing params, there comes procedure body parsing.
        this.expect(LEFT_BRACE, kind + " declaration can end without the body: Syntax: fx name(parameters) { ... } !");
        return params;
    }

    private Statement.FunctionDeclarationStatement nextNamedProcedure(Procedure.Kinds kind) {
        Token procName = this.expect(
            IDENTIFIER, "Missing " + kind + " name: You must specify a standard name for named " + kind + "s!"
        );
        return new Statement.FunctionDeclarationStatement(
            procName, this.procedureDeclaration(kind, true), this.nextBlock()
        );
    }

    private Expression.AnonymousProcedureDeclaration nextAnonymousProcedure(Procedure.Kinds kind) {
        final Token procIdentifier = this.previousToken(); // The `fx` declaration keyword is considered the identifier.
        return new Expression.AnonymousProcedureDeclaration(
            procIdentifier, this.procedureDeclaration(kind, false), this.nextBlock()
        );
    }

    private Statement returnStatement() {
        return new Statement.ReturnStatement(this.previousToken(), this.extractSingleStatementExpression());
    }

    private Statement declerationOrStatement() {
        try {
            if (this.matches(LX)) {
                return this.variableDefinitionStatement();
            }
            return this.statement();
        } catch (ParseError err) {
            this.synchronize();
            return null;
        }
    }

    private Statement statement() {
        if (this.matches(IF)) {
            return ifStatement();
        }
        if (this.matches(LOOP)) {
            return this.loopStatement();
        }
        if (this.matches(FOR)) {
            return this.forStatement();
        }
        if (this.matches(JUMP)) {
            return this.jumpStatement();
        }
        if (this.matches(LEFT_BRACE)) {
            return this.nextBlock();
        }
        if(this.matches(FX)) {
            final Token next = this.currentToken();
            if(next != null && next.type != LEFT_PAREN) {
                return this.nextNamedProcedure(Procedure.Kinds.FUNCTION);
            }
            final Expression anonymousDeclaration = this.function(this.nextAnonymousProcedure(Procedure.Kinds.FUNCTION));
            this.expect(SEMICOLON, "Missing semicolon!");
            return new Statement.ExpressionStatement(anonymousDeclaration);
        }
        if(this.matches(RETURN)) {
            return this.returnStatement();
        }
        return expressionStatement();
    }

    private Expression expression() {
        return this.assignment();
    }

    private Expression assignment() {
        final Expression left = this.ternary();
        if (!this.matches(EQUAL)) {
            return left;
        }

        final Token operator = this.tokens.get(this.position - 1);
        final Expression right = this.assignment();
        if (!(left instanceof Expression.Variable)) {
            throw this.error(operator, "Invalid lvalue before assignment!");
        }
        return new Expression.Assignment(((Expression.Variable) left).name, right);
    }

    private Expression ternary() {
        Expression left = this.or();

        while (this.matches(QUESTION)) {
            Token operator = tokens.get(this.position - 1);
            Expression middle = this.ternary();
            if (!this.matches(BANG)) {
                throw error(
                        operator,
                        "Ternary operator: `" +
                                operator.lexeme +
                                "!` requires 3 operands, Which here the third one seems missing!");
            }
            Token secondOperator = tokens.get(this.position - 1);
            Expression right = this.ternary();
            left = new Expression.Ternary(left, operator, middle, secondOperator, right);
        }
        return left;
    }

    private Expression or() {
        return this.parseLogicalExpression(this::and, OR, XOR);
    }

    private Expression and() {
        return this.parseLogicalExpression(this::equality, AND, NAND);
    }

    private Expression getRightHandOperandChecked(Token operator, Supplier<Expression> rhsParserFunction) {
        Expression right;
        try {
            right = rhsParserFunction.get();
        } catch (Exception ex) {
            throw this.error(operator, "Missing right hand operand!");
        }

        if (right instanceof Expression.Literal) {
            Expression.Literal literal = (Expression.Literal) right;
            switch (literal.type) {
                case BOOL: // DECIDE: Allow mathematical operators on BOOLs? [e.g. * for AND, +
                    // for OR, etc..]
                case NONE:
                    if (operator.type != EQUAL_EQUAL && operator.type != BANG_EQUAL
                            && operator.type != AND && operator.type != OR
                            && operator.type != XOR && operator.type != NAND) {
                        throw this.error(operator, "Invalid operand for `" + operator.lexeme + "`!");
                    }
                    break;
                case STRING:
                    if (operator.type == FORTH_SLASH || operator.type == PERCENTAGE) {
                        throw this.error(
                                operator,
                                "Invalid operator `" + operator.lexeme + "` used on string(s): '" + literal.value
                                        + "'!");
                    }
                    break;
                default:
                    break;
            }
        }
        return right;
    }

    private Expression parseBinaryExpression(Supplier<Expression> fnOperandParser, TokenType... acceptedOperators) {
        Expression left = fnOperandParser.get();

        while (this.matches(acceptedOperators)) {
            Token operator = tokens.get(this.position - 1);
            Expression right = this.getRightHandOperandChecked(operator, fnOperandParser);
            left = new Expression.Binary(left, operator, right);
        }
        return left;
    }

    private Expression parseLogicalExpression(Supplier<Expression> parser, TokenType... matchingTokens) {
        Expression left = parser.get();

        while (this.matches(matchingTokens)) {
            Token operator = tokens.get(this.position - 1);
            Expression right = parser.get();
            left = new Expression.Logical(left, operator, right);
        }
        return left;
    }

    private Expression equality() {
        return this.parseBinaryExpression(this::comparison, EQUAL_EQUAL, BANG_EQUAL);
    }

    private Expression comparison() {
        return this.parseBinaryExpression(this::term, GREATER, GREATER_EQUAL, LESS, LESS_EQUAL);
    }

    private Expression term() {
        return this.parseBinaryExpression(this::factor, PLUS, MINUS);
    }

    private Expression factor() {
        return this.parseBinaryExpression(this::unary, STAR, FORTH_SLASH, PERCENTAGE);
    }

    private Expression unary() {
        if (this.matches(BANG, MINUS, PLUS, TILDE)) {
            Token operator = tokens.get(this.position - 1);
            return new Expression.Unary(operator, this.unary());
        }
        return this.function();
    }

    private Expression[] parseCallArguments() {
        List<Expression> args = new ArrayList<>();
        if (this.matches(RIGHT_PAREN)) {
            return args.toArray(new Expression[0]);
        }
        Token argumentPassingTheLimit = null;
        do {
            args.add(this.expression());
            if (args.size() == Constants.MAX_PARAM_COUNT) {
                argumentPassingTheLimit = args.get(args.size() - 1).getIdentifier();
            }
        } while (this.matches(COMMA));
        if (argumentPassingTheLimit != null) {
            this.error(
                    argumentPassingTheLimit,
                    "Functions can not have more than " + Constants.MAX_PARAM_COUNT + " parameter!"); // Not thrown by intention
        }
        this.expect(RIGHT_PAREN, "Function call should end with a closing parentheses!");
        return args.toArray(new Expression[0]);
    }

    private Expression function() {
        return this.function(this.primary());
    }

    private Expression function(Expression callee) {
        if (this.matches(LEFT_PAREN)) {
            return new Expression.ProcedureCall(callee, this.parseCallArguments());
        }
        return callee;
    }

    private Token expect(TokenType expectedType, final String otherwiseError) {
        Token tk = this.currentToken();
        if (tk != null && tk.type != EOF && tk.type == expectedType) {
            this.position++;
            return tk;
        }
        throw error(tk, otherwiseError);
    }

    private Token expect(TokenType expectedType, final String generalError, TokenType secondExpectation, final String sndExpectationError) {
        Token tk = this.currentToken();
        if(tk == null || tk.type == EOF) {
            throw error(tk, generalError);
        }
        if (tk.type == expectedType) {
            this.position++;
            return tk;
        }
        if(tk.type == secondExpectation) {
            throw error(tk, sndExpectationError);
        }
        throw error(tk, generalError);
    }

    @SuppressWarnings("incomplete-switch")
    private Expression primary() {
        final Token token = this.takeItAndGo();
        if (token != null && token.type != EOF) {
            switch (token.type) {
                case TRUE:
                    return new Expression.Literal(true, Expression.Literal.Types.BOOL);
                case FALSE:
                    return new Expression.Literal(false, Expression.Literal.Types.BOOL);
                case NIL:
                    return new Expression.Literal(null, Expression.Literal.Types.NONE);
                case STRING:
                    return new Expression.Literal(token.literal, Expression.Literal.Types.STRING);
                case NUMBER:
                    return new Expression.Literal(token.literal, Expression.Literal.Types.NUMERIC);
                case LEFT_PAREN: {
                    Expression inside = this.expression();
                    this.expect(RIGHT_PAREN, "Unclosed parenthesis detected!");
                    return new Expression.Grouping(inside);
                }
                case FX:
                    return this.nextAnonymousProcedure(Procedure.Kinds.FUNCTION);
                case IDENTIFIER:
                    return new Expression.Variable(token);
            }
        }
        throw error(token, "What The Actual FUCK?!");
        // FIXME: Find a way fix for cases printing both errors: (WTF! & Actual Error)
    }

    @SuppressWarnings("incomplete-switch")
    private void synchronize() {
        final int tokensCount = this.tokens.size();
        if (++this.position >= tokensCount) {
            return;
        }
        for (Token token = this.tokens.get(this.position - 1); token.type != SEMICOLON
                && this.position < tokensCount; this.position++) {
            token = this.tokens.get(this.position);
            switch (token.type) {
                case CLASS:
                case IF:
                case ELSE:
                case FOR:
                case LOOP:
                case LX:
                case RETURN:
                case FX:
                case EOF:
                    return;
            }
        }
    }

    private boolean isAtTheEnd() {
        final Token tk = this.currentToken();
        return tk == null || tk.type == EOF;
    }

    private boolean checkTokenIsNot(TokenType... types) {
        final Token tk = this.currentToken();
        if (tk == null) {
            return false;
        }
        for (TokenType tt : types) {
            if (tt == tk.type) {
                return false;
            }
        }
        return true;
    }

    public List<Statement> parse() {
        List<Statement> statements = new ArrayList<>();
        try {
            while (!this.isAtTheEnd()) {
                statements.add(this.declerationOrStatement());
            }
        } catch (ParseError err) {
        }
        return statements;
    }
}
