package software.ulpgc.chess.realtime.architecture.ports.out;

import software.ulpgc.chess.realtime.architecture.model.Notice;

public interface Subscriber {
    boolean isOpen();

    void receive(Notice notice);
}
