package software.ulpgc.chess.room.architecture.model;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record RoomCode(String value) {
    public static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    public static final int LENGTH = 5;
    private static final Pattern FORMAT = Pattern.compile("[" + ALPHABET + "]{" + LENGTH + "}");

    public RoomCode {
        Objects.requireNonNull(value, "Room code is required.");
        value = value.trim().toUpperCase(Locale.ROOT);
        if (!FORMAT.matcher(value).matches())
            throw new IllegalArgumentException("Invalid room code '" + value + "': use " + LENGTH + " letters or digits.");
    }

    @Override
    public String toString() {
        return value;
    }
}
