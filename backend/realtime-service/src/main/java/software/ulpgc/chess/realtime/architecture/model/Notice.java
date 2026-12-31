package software.ulpgc.chess.realtime.architecture.model;

import java.util.Objects;
import java.util.regex.Pattern;

public record Notice(Channel channel, String event, String data) {
    private static final Pattern EVENT = Pattern.compile("[A-Z_]{1,40}");

    public Notice {
        Objects.requireNonNull(channel, "The channel is required.");
        Objects.requireNonNull(event, "The event is required.");
        Objects.requireNonNull(data, "The data is required.");
        if (!EVENT.matcher(event).matches()) throw new IllegalArgumentException("Invalid event " + event + ": use capital letters and _.");
    }
}
