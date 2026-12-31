package software.ulpgc.chess.realtime.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.realtime.architecture.model.Channel;
import software.ulpgc.chess.realtime.architecture.model.ChannelKind;
import software.ulpgc.chess.realtime.architecture.model.Notice;
import software.ulpgc.chess.realtime.architecture.ports.out.Subscriber;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class BroadcastUseCaseTest {
    private final Channel game = new Channel(ChannelKind.GAMES, "g1");
    private final Channel otherGame = new Channel(ChannelKind.GAMES, "g2");
    private final Notice moved = new Notice(game, "GAME_UPDATED", "{\"moves\":[]}");
    private final BroadcastUseCase broadcast = new BroadcastUseCase();

    @Test
    void a_notice_reaches_every_subscriber_of_its_channel_and_nobody_else() {
        FakeSubscriber white = new FakeSubscriber();
        FakeSubscriber black = new FakeSubscriber();
        FakeSubscriber spectatorOfAnotherGame = new FakeSubscriber();
        broadcast.subscribe(game, white);
        broadcast.subscribe(game, black);
        broadcast.subscribe(otherGame, spectatorOfAnotherGame);

        assertEquals(2, broadcast.publish(moved));
        assertEquals(List.of(moved), white.received);
        assertEquals(List.of(moved), black.received);
        assertTrue(spectatorOfAnotherGame.received.isEmpty());
        assertEquals(0, broadcast.publish(new Notice(new Channel(ChannelKind.ROOMS, "K7MXQ"), "ROOM_UPDATED", "{}")));
    }

    @Test
    void a_closed_or_failing_subscriber_is_removed_and_the_others_still_receive_the_notice() {
        FakeSubscriber closed = new FakeSubscriber();
        FakeSubscriber failing = new FakeSubscriber();
        FakeSubscriber healthy = new FakeSubscriber();
        closed.open = false;
        failing.fails = true;
        List.of(closed, failing, healthy).forEach(subscriber -> broadcast.subscribe(game, subscriber));

        assertEquals(1, broadcast.publish(moved));
        assertEquals(List.of(moved), healthy.received);
        assertEquals(1, broadcast.connections());
        assertEquals(1, broadcast.publish(moved));
        assertEquals(1, failing.attempts);
    }

    @Test
    void unsubscribing_forgets_the_client_and_empty_channels() {
        FakeSubscriber white = new FakeSubscriber();
        broadcast.subscribe(game, white);
        broadcast.subscribe(game, white);
        assertEquals(1, broadcast.connections());

        broadcast.unsubscribe(game, white);
        broadcast.unsubscribe(otherGame, white);

        assertEquals(0, broadcast.connections());
        assertEquals(0, broadcast.publish(moved));
    }

    @Test
    void many_clients_can_subscribe_and_leave_at_the_same_time() {
        List<FakeSubscriber> clients = IntStream.range(0, 200).mapToObj(index -> new FakeSubscriber()).toList();
        clients.parallelStream().forEach(client -> broadcast.subscribe(game, client));
        assertEquals(200, broadcast.publish(moved));

        clients.parallelStream().forEach(client -> broadcast.unsubscribe(game, client));
        assertEquals(0, broadcast.connections());
    }

    private static final class FakeSubscriber implements Subscriber {
        private final List<Notice> received = new ArrayList<>();
        private boolean open = true;
        private boolean fails;
        private int attempts;

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public synchronized void receive(Notice notice) {
            attempts++;
            if (fails) throw new IllegalStateException("connection reset");
            received.add(notice);
        }
    }
}
