package software.ulpgc.chess.realtime.infrastructure.adapters.websocket;

import io.javalin.websocket.WsContext;
import software.ulpgc.chess.realtime.architecture.model.Notice;
import software.ulpgc.chess.realtime.architecture.ports.out.Subscriber;

public final class WebSocketSubscriber implements Subscriber {
    private final WsContext connection;
    private final NoticeJson json;

    public WebSocketSubscriber(WsContext connection, NoticeJson json) {
        this.connection = connection;
        this.json = json;
    }

    @Override
    public boolean isOpen() {
        return connection.session.isOpen();
    }

    @Override
    public synchronized void receive(Notice notice) {
        connection.send(json.write(notice));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WebSocketSubscriber subscriber && subscriber.connection.sessionId().equals(connection.sessionId());
    }

    @Override
    public int hashCode() {
        return connection.sessionId().hashCode();
    }
}
