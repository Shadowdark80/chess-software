package software.ulpgc.chess.realtime.architecture.domain;

import software.ulpgc.chess.realtime.architecture.model.Channel;
import software.ulpgc.chess.realtime.architecture.model.Notice;
import software.ulpgc.chess.realtime.architecture.ports.in.BroadcastService;
import software.ulpgc.chess.realtime.architecture.ports.out.Subscriber;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class BroadcastUseCase implements BroadcastService {
    private static final System.Logger LOG = System.getLogger(BroadcastUseCase.class.getName());

    private final Map<Channel, Set<Subscriber>> subscribers = new ConcurrentHashMap<>();

    @Override
    public void subscribe(Channel channel, Subscriber subscriber) {
        subscribers.compute(channel, (key, current) -> with(current, subscriber));
    }

    @Override
    public void unsubscribe(Channel channel, Subscriber subscriber) {
        subscribers.computeIfPresent(channel, (key, current) -> without(current, subscriber));
    }

    @Override
    public int publish(Notice notice) {
        List<Subscriber> audience = List.copyOf(subscribers.getOrDefault(notice.channel(), Set.of()));
        return (int) audience.stream().filter(subscriber -> deliver(notice, subscriber)).count();
    }

    @Override
    public int connections() {
        return subscribers.values().stream().mapToInt(Set::size).sum();
    }

    private boolean deliver(Notice notice, Subscriber subscriber) {
        if (!subscriber.isOpen()) return drop(notice.channel(), subscriber);
        try {
            subscriber.receive(notice);
            return true;
        } catch (RuntimeException error) {
            LOG.log(System.Logger.Level.WARNING, "A subscriber of " + notice.channel() + " failed and was removed: " + error.getMessage());
            return drop(notice.channel(), subscriber);
        }
    }

    private boolean drop(Channel channel, Subscriber subscriber) {
        unsubscribe(channel, subscriber);
        return false;
    }

    private static Set<Subscriber> with(Set<Subscriber> current, Subscriber subscriber) {
        Set<Subscriber> channelSubscribers = current == null ? ConcurrentHashMap.newKeySet() : current;
        channelSubscribers.add(subscriber);
        return channelSubscribers;
    }

    private static Set<Subscriber> without(Set<Subscriber> current, Subscriber subscriber) {
        current.remove(subscriber);
        return current.isEmpty() ? null : current;
    }
}
