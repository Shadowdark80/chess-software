package software.ulpgc.chess.realtime.architecture.model;

import java.util.Objects;
import java.util.regex.Pattern;

public record Channel(ChannelKind kind, String id) {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    public Channel {
        Objects.requireNonNull(kind, "The channel kind is required.");
        Objects.requireNonNull(id, "The channel id is required.");
        if (!ID.matcher(id).matches()) throw new IllegalArgumentException("Invalid channel id: " + id + ".");
    }

    @Override
    public String toString() {
        return kind.path() + "/" + id;
    }
}
