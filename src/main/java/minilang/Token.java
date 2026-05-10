package minilang;

import org.jetbrains.annotations.NotNull;

public record Token(TokenType type, String value, int line) {

    @Override
    @NotNull
    public String toString() {
        return String.format("Token(%s, %s, line=%d)", type, value, line);
    }
}
