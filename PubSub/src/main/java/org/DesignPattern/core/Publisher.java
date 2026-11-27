package org.DesignPattern.core;

import org.DesignPattern.PubSubService;
import org.DesignPattern.entity.Message;

public class Publisher {
    private final String id;
    private PubSubService service;

    public Publisher(String id) {
        this.id = id;
        service = PubSubService.getInstance();
    }

    public void publish(String topic, String payload){
        Message message = new Message(payload);
        service.publish(topic, message);
    }
}
