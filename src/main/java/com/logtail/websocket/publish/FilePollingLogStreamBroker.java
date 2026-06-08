package com.logtail.websocket.publish;

import com.logtail.tailing.TailLogService;
import com.logtail.websocket.connection.LogStreamBroker;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

@Component
public class FilePollingLogStreamBroker implements LogStreamBroker {

    private static final Logger log = LoggerFactory.getLogger(FilePollingLogStreamBroker.class);

    @Value("${log-viewer.poll-interval-ms:500}")
    private long pollIntervalMs;

    private final Set<WebSocketSession> subscribers = ConcurrentHashMap.newKeySet();
    private final TailLogService tailLogService;
    private ScheduledExecutorService scheduler;

    public FilePollingLogStreamBroker(TailLogService tailLogService) {
        this.tailLogService = tailLogService;
    }

    @PostConstruct
    void start() {
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleWithFixedDelay(this::publish, 0, pollIntervalMs, TimeUnit.MILLISECONDS);
        scheduler.scheduleWithFixedDelay(this::logSubscriberStates, 5, 5, TimeUnit.SECONDS);
    }

    @PreDestroy
    void stop() { scheduler.shutdownNow(); }

    @Override
    public void subscribe(WebSocketSession session) {
        subscribers.add(session);
        log.info("Subscribed: {} (total={})", session.getId(), subscribers.size());
    }

    @Override
    public void unsubscribe(WebSocketSession session) {
        if (subscribers.remove(session)) {
            log.info("Unsubscribed: {} (total={})", session.getId(), subscribers.size());
        }
    }

    @Override
    public void publish() {
        List<String> lines = tailLogService.tail();
        if (lines.isEmpty()) return;

        subscribers.removeIf(session -> !session.isOpen());
        subscribers.forEach(session -> {
            try {
                for (String line : lines)
                    session.sendMessage(new TextMessage(line));
            } catch (Exception e) {
                log.warn("Send failed for {}: {}", session.getId(), e.getMessage());
                subscribers.remove(session);
            }
        });
    }

    private void logSubscriberStates() {
        if (subscribers.isEmpty()) { log.info("[subscribers] none"); return; }
        subscribers.forEach(s -> log.info("[subscribers] id={} open={}", s.getId(), s.isOpen()));
    }
}
