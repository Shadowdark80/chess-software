package software.ulpgc.chess.player.architecture.model;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public record Player(UUID id, String username, Instant createdAt) {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_-]{3,20}");

    public Player {
        Objects.requireNonNull(id, "Player id is required.");
        Objects.requireNonNull(username, "username is required.");
        Objects.requireNonNull(createdAt, "Creation date is required.");
        requireValid(username);
    }

    public static String normalize(String username) {
        return username.toLowerCase(Locale.ROOT);
    }

    public String normalizedUsername() {
        return normalize(username);
    }

    private static void requireValid(String username) {
        if (!USERNAME.matcher(username).matches())
            throw new IllegalArgumentException("Invalid username '" + username + "': use 3-20 letters, digits, _ or -.");
    }
}
