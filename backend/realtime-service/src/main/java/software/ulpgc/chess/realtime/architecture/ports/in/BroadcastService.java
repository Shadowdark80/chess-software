package software.ulpgc.chess.realtime.architecture.ports.in;

import software.ulpgc.chess.realtime.architecture.model.Channel;
import software.ulpgc.chess.realtime.architecture.model.Notice;
import software.ulpgc.chess.realtime.architecture.ports.out.Subscriber;

public interface BroadcastService {
    void subscribe(Channel channel, Subscriber subscriber);

    void unsubscribe(Channel channel, Subscriber subscriber);

    int publish(Notice notice);

    int connections();
}
