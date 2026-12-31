package software.ulpgc.chess.realtime.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsContext;
import software.ulpgc.chess.realtime.architecture.dtos.HealthResponse;
import software.ulpgc.chess.realtime.architecture.dtos.PublishResponse;
import software.ulpgc.chess.realtime.architecture.model.Channel;
import software.ulpgc.chess.realtime.architecture.model.ChannelKind;
import software.ulpgc.chess.realtime.architecture.ports.in.BroadcastService;
import software.ulpgc.chess.realtime.infrastructure.adapters.websocket.NoticeJson;
import software.ulpgc.chess.realtime.infrastructure.adapters.websocket.WebSocketSubscriber;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public class RealtimeController {
    private static final String CHANNEL = "channel";

    private final BroadcastService service;
    private final NoticeJson json;
    private final Gson gson;
    private final Duration pingEvery;

    public RealtimeController(BroadcastService service, Gson gson, Duration pingEvery) {
        this.service = service;
        this.json = new NoticeJson(gson);
        this.gson = gson;
        this.pingEvery = pingEvery;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> reply(ctx, 200, new HealthResponse("UP", service.connections())));
        app.post("/notices", ctx -> reply(ctx, 202, new PublishResponse(service.publish(json.read(ctx.body())))));
        app.ws("/ws/{kind}/{id}", ws -> {
            ws.onConnect(this::connect);
            ws.onClose(this::disconnect);
            ws.onError(this::disconnect);
        });
    }

    private void connect(WsConnectContext ctx) {
        Channel channel = new Channel(ChannelKind.parse(ctx.pathParam("kind")), ctx.pathParam("id"));
        ctx.attribute(CHANNEL, channel);
        ctx.enableAutomaticPings(pingEvery.toMillis(), TimeUnit.MILLISECONDS);
        service.subscribe(channel, new WebSocketSubscriber(ctx, json));
    }

    private void disconnect(WsContext ctx) {
        ctx.disableAutomaticPings();
        Optional.ofNullable(ctx.<Channel>attribute(CHANNEL)).ifPresent(channel -> service.unsubscribe(channel, new WebSocketSubscriber(ctx, json)));
    }

    private void reply(Context ctx, int status, Object body) {
        ctx.status(status).contentType("application/json").result(gson.toJson(body));
    }
}
