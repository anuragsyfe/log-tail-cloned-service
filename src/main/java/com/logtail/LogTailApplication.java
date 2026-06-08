package com.logtail;

import com.logtail.websocket.connection.LogWebSocketHandler;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@SpringBootApplication
@EnableWebSocket
public class LogTailApplication implements WebSocketConfigurer {

    private final LogWebSocketHandler handler;

    LogTailApplication(LogWebSocketHandler handler) {
        this.handler = handler;
    }

    public static void main(String[] args) {
        SpringApplication.run(LogTailApplication.class, args);
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/log/ws").setAllowedOrigins("*");
    }
}
