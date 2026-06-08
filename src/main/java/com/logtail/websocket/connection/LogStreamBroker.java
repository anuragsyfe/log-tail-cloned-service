package com.logtail.websocket.connection;

import org.springframework.web.socket.WebSocketSession;

public interface LogStreamBroker {
    void subscribe(WebSocketSession session);
    void unsubscribe(WebSocketSession session);
    void publish();
}
