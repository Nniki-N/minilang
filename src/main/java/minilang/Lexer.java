package minilang;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Converts raw source text into a list of tokens.
public final class Lexer {

    private static final Map<String, TokenType> KEYWORDS = Map.of(
            "if", TokenType.IF,
            "then", TokenType.THEN,
            "else", TokenType.ELSE,
            "while", TokenType.WHILE,
            "do", TokenType.DO,
            "fun", TokenType.FUN,
            "return", TokenType.RETURN,
            "true", TokenType.TRUE,
            "false", TokenType.FALSE
    );

    private final String source;
    private int pos = 0;
    private int line = 1;

    public Lexer(final String source) {
        this.source = source;
    }

    public List<Token> tokenize() {
        final List<Token> tokens = new ArrayList<>();

        while (pos < source.length()) {
            skipHorizontalWhitespace();
            if (pos >= source.length()) {
                break;
            }

            final char current = source.charAt(pos);

            if (isNewline(current)) {
                // Newlines are emitted as tokens. They act as statement terminators
                tokens.add(consumeNewline());
            } else if (isComma(current)) {
                tokens.add(new Token(TokenType.COMMA, ",", line));
                pos++;
            } else if (Character.isDigit(current)) {
                tokens.add(readNumber());
            } else if (isIdentifierStart(current)) {
                tokens.add(readIdentifier());
            } else {
                tokens.add(readOperatorOrDelimiter());
            }
        }

        tokens.add(new Token(TokenType.EOF, "", line));
        return tokens;
    }

    private void skipHorizontalWhitespace() {
        while (pos < source.length()) {
            final char current = source.charAt(pos);
            final boolean isHorizontalSpace = current == ' ' || current == '\t';

            if (!isHorizontalSpace) {
                break;
            }
            pos++;
        }
    }

    private boolean isNewline(final char c) {
        return c == '\n' || c == '\r';
    }

    private boolean isComma(final char c) {
        return c == ',';
    }

    private boolean isIdentifierStart(final char c) {
        return Character.isLetter(c) || c == '_';
    }

    private Token consumeNewline() {
        final Token token = new Token(TokenType.NEWLINE, "\\n", line);

        if (source.charAt(pos) == '\r') {
            pos++;

            final boolean isWindowsLineEnding = pos < source.length() && source.charAt(pos) == '\n';

            if (isWindowsLineEnding) {
                pos++;
            }
        } else {
            pos++;
        }

        line++;
        return token;
    }

    private Token readNumber() {
        final int start = pos;

        while (pos < source.length() && Character.isDigit(source.charAt(pos))) {
            pos++;
        }

        final boolean hasFractionalPart =
                pos < source.length()
                        && source.charAt(pos) == '.'
                        && pos + 1 < source.length()
                        && Character.isDigit(source.charAt(pos + 1));

        if (hasFractionalPart) {
            do {
                pos++;
            } while (pos < source.length() && Character.isDigit(source.charAt(pos)));
        }

        return new Token(TokenType.NUMBER, source.substring(start, pos), line);
    }

    private Token readIdentifier() {
        final int start = pos;

        while (pos < source.length() && isIdentifierContinuation(source.charAt(pos))) {
            pos++;
        }

        final String text = source.substring(start, pos);
        final TokenType type = KEYWORDS.getOrDefault(text, TokenType.IDENTIFIER);

        return new Token(type, text, line);
    }

    private boolean isIdentifierContinuation(final char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private Token readOperatorOrDelimiter() {
        // Try two-character operators first (e.g. == != <= >=) before falling back to single-char
        final boolean hasNextChar = pos + 1 < source.length();

        if (hasNextChar) {
            final String twoChars = source.substring(pos, pos + 2);
            final TokenType twoCharType = twoCharOperator(twoChars);

            if (twoCharType != null) {
                pos += 2;
                return new Token(twoCharType, twoChars, line);
            }
        }

        return readSingleCharToken();
    }

    private TokenType twoCharOperator(final String two) {
        return switch (two) {
            case "==" -> TokenType.EQ;
            case "!=" -> TokenType.NEQ;
            case "<=" -> TokenType.LTE;
            case ">=" -> TokenType.GTE;
            case "&&" -> TokenType.AND;
            case "||" -> TokenType.OR;
            default -> null;
        };
    }

    private Token readSingleCharToken() {
        final char c = source.charAt(pos);

        final TokenType type = switch (c) {
            case '+' -> TokenType.PLUS;
            case '-' -> TokenType.MINUS;
            case '*' -> TokenType.STAR;
            case '/' -> TokenType.SLASH;
            case '%' -> TokenType.PERCENT;
            case '<' -> TokenType.LT;
            case '>' -> TokenType.GT;
            case '=' -> TokenType.ASSIGN;
            case '(' -> TokenType.LPAREN;
            case ')' -> TokenType.RPAREN;
            case '{' -> TokenType.LBRACE;
            case '}' -> TokenType.RBRACE;
            case '!' -> TokenType.NOT;
            default -> throw new LangException("Unexpected character '" + c + "' at line " + line);
        };

        pos++;
        return new Token(type, String.valueOf(c), line);
    }
}
