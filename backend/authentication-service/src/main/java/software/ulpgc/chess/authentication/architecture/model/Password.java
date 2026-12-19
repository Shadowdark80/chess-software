package software.ulpgc.chess.authentication.architecture.model;

import java.util.Objects;

public record Password(String value) {
    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 64;

    public Password {
        Objects.requireNonNull(value, "password is required.");
    }

    public Password requireStrongEnough() {
        if (!hasAllowedLength())
            throw new IllegalArgumentException("The password must have between " + MIN_LENGTH + " and " + MAX_LENGTH + " characters.");
        return this;
    }

    private boolean hasAllowedLength() {
        return value.length() >= MIN_LENGTH && value.length() <= MAX_LENGTH;
    }

    @Override
    public String toString() {
        return "Password[****]";
    }
}
