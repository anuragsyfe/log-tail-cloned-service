package com.logtail.websocket.connection;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class LogWebSocketHandler extends TextWebSocketHandler {

    private final LogStreamBroker broker;

    public LogWebSocketHandler(LogStreamBroker broker) {
        this.broker = broker;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        broker.subscribe(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        broker.unsubscribe(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable ex) {
        broker.unsubscribe(session);
    }

}
