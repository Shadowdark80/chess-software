package software.ulpgc.chess.authentication.architecture.model;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public record Credential(UUID playerId, String username, String passwordHash, Instant createdAt) {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_-]{3,20}");

    public Credential {
        Objects.requireNonNull(playerId, "Player id is required.");
        Objects.requireNonNull(passwordHash, "Password hash is required.");
        Objects.requireNonNull(createdAt, "Creation date is required.");
        requireValidUsername(username);
    }

    public static String requireValidUsername(String username) {
        Objects.requireNonNull(username, "username is required.");
        if (!USERNAME.matcher(username).matches())
            throw new IllegalArgumentException("Invalid username '" + username + "': use 3-20 letters, digits, _ or -.");
        return username;
    }

    public static String normalize(String username) {
        return username.toLowerCase(Locale.ROOT);
    }

    public Player player() {
        return new Player(playerId, username);
    }

    @Override
    public String toString() {
        return "Credential[playerId=" + playerId + ", username=" + username + "]";
    }
}
