package minilang;

import java.util.ArrayList;
import java.util.List;

// Turns a list of tokens into an Abstract Syntax Tree.
// Uses recursive descent: one method per grammar rule, calling each other recursively.
public final class Parser {

    private final List<Token> tokens;
    private int pos = 0;

    public Parser(final List<Token> tokens) {
        this.tokens = tokens;
    }

    public Node.Program parse() {
        skipNewlines();

        final List<Node.Stmt> stmts = new ArrayList<>();

        while (!check(TokenType.EOF)) {
            stmts.add(parseStmt());
            skipTerminators();
        }

        return new Node.Program(stmts);
    }

    private Node.Stmt parseStmt() {
        if (check(TokenType.LBRACE)) {
            return parseBlock();
        } else if (check(TokenType.FUN)) {
            return parseFunDef();
        } else if (check(TokenType.IF)) {
            return parseIf();
        } else if (check(TokenType.WHILE)) {
            return parseWhile();
        } else if (check(TokenType.RETURN)) {
            return parseReturn();
        }

        final boolean isAssignment = check(TokenType.IDENTIFIER) && nextTokenIsAssign();

        if (isAssignment) {
            return parseAssignment();
        }

        return new Node.Stmt.ExprStmt(parseExpr());
    }

    private Node.Stmt parseBlock() {
        consume(TokenType.LBRACE);
        final List<Node.Stmt> stmts = parseStmtList();
        consume(TokenType.RBRACE);

        return new Node.Stmt.Block(stmts);
    }

    // Parses the body of a while loop: one statement, then any comma-separated continuations.
    // Only while uses this, if/else branches always get exactly one statement.
    private Node.Stmt parseStmtSequence() {
        final Node.Stmt first = parseStmt();
        final boolean hasMoreStmts = check(TokenType.COMMA);

        if (!hasMoreStmts) {
            return first;
        }

        final List<Node.Stmt> stmts = new ArrayList<>();
        stmts.add(first);

        while (check(TokenType.COMMA)) {
            advance();
            skipNewlines();

            final boolean sequenceEnded = check(TokenType.RBRACE) || check(TokenType.EOF) || check(TokenType.NEWLINE);

            if (sequenceEnded) {
                break;
            }

            stmts.add(parseStmt());
        }

        return new Node.Stmt.Block(stmts);
    }

    private Node.Stmt.Assign parseAssignment() {
        final String name = consume(TokenType.IDENTIFIER).value();
        consume(TokenType.ASSIGN);
        final Node.Expr value = parseExpr();

        return new Node.Stmt.Assign(name, value);
    }

    private Node.Stmt parseIf() {
        consume(TokenType.IF);
        final Node.Expr cond = parseExpr();

        consume(TokenType.THEN);

        // Skip newlines so the then-body can be on the next line:
        skipNewlines();

        final Node.Stmt thenBranch = parseStmt();

        // Skip newlines so else can be on the next line after the then-body:
        skipNewlines();

        final boolean hasElse = check(TokenType.ELSE);
        Node.Stmt elseBranch = null;

        if (hasElse) {
            consume(TokenType.ELSE);

            // Same
            skipNewlines();

            elseBranch = parseStmt();
        }

        return new Node.Stmt.If(cond, thenBranch, elseBranch);
    }

    private Node.Stmt parseWhile() {
        consume(TokenType.WHILE);
        final Node.Expr cond = parseExpr();

        consume(TokenType.DO);
        final Node.Stmt body = parseStmtSequence();

        return new Node.Stmt.While(cond, body);
    }

    private Node.Stmt parseFunDef() {
        consume(TokenType.FUN);
        final String name = consume(TokenType.IDENTIFIER).value();

        consume(TokenType.LPAREN);
        final List<String> params = parseParamNames();
        consume(TokenType.RPAREN);

        consume(TokenType.LBRACE);
        final List<Node.Stmt> body = parseStmtList();
        consume(TokenType.RBRACE);

        return new Node.Stmt.FunDef(name, params, new Node.Stmt.Block(body));
    }

    private List<String> parseParamNames() {
        final List<String> params = new ArrayList<>();
        skipNewlines();

        if (check(TokenType.RPAREN)) {
            return params;
        }

        params.add(consume(TokenType.IDENTIFIER).value());

        while (check(TokenType.COMMA) || check(TokenType.NEWLINE)) {
            advance();
            skipNewlines();

            if (check(TokenType.RPAREN)) {
                break;
            }

            params.add(consume(TokenType.IDENTIFIER).value());
        }

        return params;
    }

    // Collects statements separated by commas or newlines until } or EOF.
    // Used inside { } blocks where the closing brace is the explicit end marker.
    private List<Node.Stmt> parseStmtList() {
        final List<Node.Stmt> stmts = new ArrayList<>();
        skipTerminators();

        while (!check(TokenType.RBRACE) && !check(TokenType.EOF)) {
            stmts.add(parseStmt());
            skipTerminators();
        }

        return stmts;
    }

    private Node.Stmt.Return parseReturn() {
        consume(TokenType.RETURN);
        final boolean returnsValue = !check(TokenType.NEWLINE) && !check(TokenType.COMMA) && !check(TokenType.RBRACE) && !check(TokenType.EOF);

        if (returnsValue) {
            return new Node.Stmt.Return(parseExpr());
        }

        return new Node.Stmt.Return(null);
    }

    private Node.Expr parseExpr() {
        return parseOr();
    }

    private Node.Expr parseOr() {
        Node.Expr left = parseAnd();

        while (check(TokenType.OR)) {
            final String op = advance().value();
            left = new Node.Expr.BinOp(op, left, parseAnd());
        }

        return left;
    }

    private Node.Expr parseAnd() {
        Node.Expr left = parseEquality();

        while (check(TokenType.AND)) {
            final String op = advance().value();
            left = new Node.Expr.BinOp(op, left, parseEquality());
        }

        return left;
    }

    private Node.Expr parseEquality() {
        Node.Expr left = parseRelational();

        while (check(TokenType.EQ) || check(TokenType.NEQ)) {
            final String op = advance().value();
            left = new Node.Expr.BinOp(op, left, parseRelational());
        }

        return left;
    }

    private Node.Expr parseRelational() {
        Node.Expr left = parseAddition();

        while (isRelationalOp()) {
            final String op = advance().value();
            left = new Node.Expr.BinOp(op, left, parseAddition());
        }

        return left;
    }

    private boolean isRelationalOp() {
        return check(TokenType.LT) || check(TokenType.LTE) || check(TokenType.GT) || check(TokenType.GTE);
    }

    private Node.Expr parseAddition() {
        Node.Expr left = parseMultiplication();

        while (check(TokenType.PLUS) || check(TokenType.MINUS)) {
            final String op = advance().value();
            left = new Node.Expr.BinOp(op, left, parseMultiplication());
        }

        return left;
    }

    private Node.Expr parseMultiplication() {
        Node.Expr left = parseUnary();

        while (check(TokenType.STAR) || check(TokenType.SLASH) || check(TokenType.PERCENT)) {
            final String op = advance().value();
            left = new Node.Expr.BinOp(op, left, parseUnary());
        }

        return left;
    }

    private Node.Expr parseUnary() {
        if (check(TokenType.NOT)) {
            advance();
            return new Node.Expr.UnaryOp("!", parseUnary());
        } else if (check(TokenType.MINUS)) {
            advance();
            return new Node.Expr.UnaryOp("-", parseUnary());
        }

        return parsePrimary();
    }

    private Node.Expr parsePrimary() {
        final Token tok = peek();

        if (tok.type() == TokenType.NUMBER) {
            advance();
            return new Node.Expr.NumberLit(Double.parseDouble(tok.value()));
        } else if (tok.type() == TokenType.TRUE) {
            advance();
            return new Node.Expr.BoolLit(true);
        } else if (tok.type() == TokenType.FALSE) {
            advance();
            return new Node.Expr.BoolLit(false);
        } else if (tok.type() == TokenType.IDENTIFIER) {
            advance();

            // If an identifier is immediately followed by (, it is a function call
            final boolean isFunctionCall = check(TokenType.LPAREN);

            if (isFunctionCall) {
                consume(TokenType.LPAREN);
                final List<Node.Expr> args = parseArgList();
                consume(TokenType.RPAREN);

                return new Node.Expr.Call(tok.value(), args);
            }

            return new Node.Expr.Var(tok.value());
        } else if (tok.type() == TokenType.LPAREN) {
            advance();
            final Node.Expr inner = parseExpr();
            consume(TokenType.RPAREN);

            return inner;
        }

        throw new LangException("Unexpected token " + tok + " while parsing expression");
    }

    private List<Node.Expr> parseArgList() {
        final List<Node.Expr> args = new ArrayList<>();

        skipNewlines();

        if (check(TokenType.RPAREN)) {
            return args;
        }

        args.add(parseExpr());

        while (check(TokenType.COMMA)) {
            advance();
            skipNewlines();

            if (check(TokenType.RPAREN)) {
                break;
            }

            args.add(parseExpr());
        }

        return args;
    }

    private Token peek() {
        return tokens.get(pos);
    }

    private boolean check(final TokenType type) {
        return peek().type() == type;
    }

    private boolean nextTokenIsAssign() {
        final int nextPos = pos + 1;
        final boolean nextPosExists = nextPos < tokens.size();

        if (!nextPosExists) {
            return false;
        }

        return tokens.get(nextPos).type() == TokenType.ASSIGN;
    }

    private Token advance() {
        final Token t = tokens.get(pos);
        final boolean notAtEnd = pos < tokens.size() - 1;

        if (notAtEnd) {
            pos++;
        }

        return t;
    }

    private Token consume(final TokenType type) {
        final boolean wrongType = !check(type);

        if (wrongType) {
            throw new LangException("Expected " + type + " but got " + peek() + " at line " + peek().line());
        }

        return advance();
    }

    private void skipNewlines() {
        while (check(TokenType.NEWLINE)) {
            advance();
        }
    }

    private void skipTerminators() {
        while (check(TokenType.NEWLINE) || check(TokenType.COMMA)) {
            advance();
        }
    }
}
