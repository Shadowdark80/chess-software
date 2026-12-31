package software.ulpgc.chess.realtime.architecture.model;

import java.util.Arrays;

public enum ChannelKind {
    GAMES("games"),
    ROOMS("rooms");

    private final String path;

    ChannelKind(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }

    public static ChannelKind parse(String path) {
        return Arrays.stream(values())
                .filter(kind -> kind.path.equals(path))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown channel " + path + ": use games or rooms."));
    }
}
