package software.ulpgc.chess.realtime.infrastructure.adapters.websocket;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import software.ulpgc.chess.realtime.architecture.model.Channel;
import software.ulpgc.chess.realtime.architecture.model.ChannelKind;
import software.ulpgc.chess.realtime.architecture.model.Notice;

import java.util.Optional;

public class NoticeJson {
    private final Gson gson;

    public NoticeJson(Gson gson) {
        this.gson = gson;
    }

    public Notice read(String body) {
        JsonObject json = Optional.ofNullable(gson.fromJson(body, JsonObject.class))
                .orElseThrow(() -> new NullPointerException("A JSON body is required."));
        Channel channel = new Channel(ChannelKind.parse(text(json, "channel")), text(json, "id"));
        return new Notice(channel, text(json, "event"), required(json, "data").toString());
    }

    public String write(Notice notice) {
        JsonObject json = new JsonObject();
        json.addProperty("channel", notice.channel().kind().path());
        json.addProperty("id", notice.channel().id());
        json.addProperty("event", notice.event());
        json.add("data", JsonParser.parseString(notice.data()));
        return gson.toJson(json);
    }

    private static String text(JsonObject json, String field) {
        JsonElement value = required(json, field);
        if (!value.isJsonPrimitive()) throw new IllegalArgumentException(field + " must be a text.");
        return value.getAsString();
    }

    private static JsonElement required(JsonObject json, String field) {
        return Optional.ofNullable(json.get(field))
                .filter(value -> !value.isJsonNull())
                .orElseThrow(() -> new NullPointerException(field + " is required."));
    }
}
