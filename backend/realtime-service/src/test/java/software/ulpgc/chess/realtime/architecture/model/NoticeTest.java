package software.ulpgc.chess.realtime.architecture.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NoticeTest {
    @Test
    void a_channel_is_a_game_or_a_room_with_a_safe_id() {
        assertEquals("games/3f2a-91", new Channel(ChannelKind.parse("games"), "3f2a-91").toString());
        assertEquals(ChannelKind.ROOMS, ChannelKind.parse("rooms"));
        assertThrows(IllegalArgumentException.class, () -> ChannelKind.parse("players"));
        assertThrows(IllegalArgumentException.class, () -> new Channel(ChannelKind.GAMES, "../admin"));
        assertThrows(IllegalArgumentException.class, () -> new Channel(ChannelKind.GAMES, "x".repeat(65)));
        assertThrows(NullPointerException.class, () -> new Channel(null, "g1"));
        assertThrows(NullPointerException.class, () -> new Channel(ChannelKind.GAMES, null));
    }

    @Test
    void a_notice_needs_a_channel_an_event_in_capitals_and_data() {
        Channel game = new Channel(ChannelKind.GAMES, "g1");
        assertEquals("GAME_UPDATED", new Notice(game, "GAME_UPDATED", "{}").event());
        assertThrows(IllegalArgumentException.class, () -> new Notice(game, "game updated", "{}"));
        assertThrows(NullPointerException.class, () -> new Notice(null, "GAME_UPDATED", "{}"));
        assertThrows(NullPointerException.class, () -> new Notice(game, null, "{}"));
        assertThrows(NullPointerException.class, () -> new Notice(game, "GAME_UPDATED", null));
    }
}
