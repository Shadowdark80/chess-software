package software.ulpgc.chess.realtime.infrastructure.adapters.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;
import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.realtime.architecture.model.Notice;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class NoticeJsonTest {
    private final NoticeJson json = new NoticeJson(new Gson());

    @Test
    void reads_and_writes_a_notice_keeping_the_data_exactly_as_it_came() {
        String body = "{\"channel\":\"rooms\",\"id\":\"K7MXQ\",\"event\":\"ROOM_UPDATED\",\"data\":{\"status\":\"PLAYING\",\"version\":3}}";
        Notice notice = json.read(body);
        assertEquals("rooms/K7MXQ", notice.channel().toString());
        assertEquals(body, json.write(notice));
    }

    @Test
    void the_data_cannot_be_null() {
        NullPointerException error = assertThrows(NullPointerException.class,
                () -> json.read("{\"channel\":\"games\",\"id\":\"g1\",\"event\":\"GAME_UPDATED\",\"data\":null}"));
        assertEquals("data is required.", error.getMessage());
    }

    @Test
    void two_subscribers_are_the_same_when_they_wrap_the_same_connection() {
        WebSocketSubscriber first = new WebSocketSubscriber(connection("session-1"), json);
        assertEquals(first, new WebSocketSubscriber(connection("session-1"), json));
        assertEquals(first.hashCode(), new WebSocketSubscriber(connection("session-1"), json).hashCode());
        assertNotEquals(first, new WebSocketSubscriber(connection("session-2"), json));
        assertNotEquals(first, "session-1");
    }

    private static WsContext connection(String sessionId) {
        Session session = (Session) Proxy.newProxyInstance(Session.class.getClassLoader(), new Class<?>[]{Session.class}, (proxy, method, arguments) -> null);
        return new WsContext(sessionId, session) {
        };
    }
}
