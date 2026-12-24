package software.ulpgc.chess.room.architecture.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record Room(RoomCode code, Player host, Player guest, RoomStatus status, String gameId, Instant createdAt) {

    public Room {
        Objects.requireNonNull(code, "Room code is required.");
        Objects.requireNonNull(host, "Host is required.");
        Objects.requireNonNull(status, "Status is required.");
        Objects.requireNonNull(createdAt, "Creation date is required.");
    }

    public static Room createNewRoom(RoomCode code, Player host, Instant now) {
        return new Room(code, host, null, RoomStatus.WAITING, null, now);
    }

    public Optional<Player> rival() {
        return Optional.ofNullable(guest);
    }

    public Optional<String> game() {
        return Optional.ofNullable(gameId);
    }

    public boolean isHost(Player player) {
        return host.id().equals(player.id());
    }

    public Room joinedBy(Player player) {
        requireWaiting();
        if (isHost(player)) throw new IllegalStateException("This is your own room: share the code " + code + " with your rival.");
        return new Room(code, host, player, RoomStatus.PLAYING, null, createdAt);
    }

    public Room playing(String newGameId) {
        return new Room(code, host, guest, RoomStatus.PLAYING, Objects.requireNonNull(newGameId), createdAt);
    }

    public Room closedBy(Player player) {
        if (!isHost(player)) throw new SecurityException("Only the host can close room " + code + ".");
        requireWaiting();
        return new Room(code, host, null, RoomStatus.CLOSED, null, createdAt);
    }

    private void requireWaiting() {
        if (status != RoomStatus.WAITING) throw new IllegalStateException("Room " + code + " is not waiting for a rival: it is " + status + ".");
    }
}
