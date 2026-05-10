package minilang;

public enum TokenType {
    // Literals
    NUMBER, IDENTIFIER, TRUE, FALSE,

    // Operators
    PLUS, MINUS, STAR, SLASH, PERCENT,
    EQ, NEQ, LT, LTE, GT, GTE,
    AND, OR, NOT,
    ASSIGN,

    // Delimiters
    LPAREN, RPAREN, LBRACE, RBRACE,
    COMMA, NEWLINE,

    // Keywords
    IF, THEN, ELSE,
    WHILE, DO,
    FUN, RETURN,

    EOF
}
