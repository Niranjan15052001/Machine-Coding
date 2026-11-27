package org.DesignPattern.entity;

import java.util.UUID;

public class Message {
    private final UUID id;
    private final String message;
    private final long timeStamp;
    public Message(String message) {
        this.message = message;
        this.id = UUID.randomUUID();
        this.timeStamp = System.currentTimeMillis();
    }

    public UUID getId() {
        return id;
    }

    public String getMessage() {
        return message;
    }

    public long getTimeStamp() {
        return timeStamp;
    }
}
