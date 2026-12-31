package software.ulpgc.chess.room.infrastructure.adapters.realtime;

import com.google.gson.Gson;
import software.ulpgc.chess.room.architecture.dtos.RoomResponse;
import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.ports.out.RoomUpdatedListener;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public class RealtimeRoomListener implements RoomUpdatedListener {
    private static final System.Logger LOG = System.getLogger(RealtimeRoomListener.class.getName());

    private final URI endpoint;
    private final HttpClient client;
    private final Gson gson;

    public RealtimeRoomListener(String realtimeServiceUrl, HttpClient client, Gson gson) {
        this.endpoint = URI.create(realtimeServiceUrl + "/notices");
        this.client = client;
        this.gson = gson;
    }

    @Override
    public void onRoomUpdated(Room room) {
        deliver(room).whenComplete((status, error) -> report(room, status, error));
    }

    CompletableFuture<Integer> deliver(Room room) {
        String body = gson.toJson(new Notice("rooms", room.code().value(), "ROOM_UPDATED", RoomResponse.from(room)));
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(2))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.sendAsync(request, HttpResponse.BodyHandlers.discarding()).thenApply(HttpResponse::statusCode);
    }

    private void report(Room room, Integer status, Throwable error) {
        if (error != null) LOG.log(System.Logger.Level.WARNING, "realtime-service did not get room " + room.code() + ": " + error.getMessage());
        else if (status >= 400) LOG.log(System.Logger.Level.WARNING, "realtime-service rejected room " + room.code() + " with status " + status);
    }

    private record Notice(String channel, String id, String event, RoomResponse data) {
    }
}
