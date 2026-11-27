package org.DesignPattern.core;

import org.DesignPattern.entity.Message;
import org.DesignPattern.subscriber.ISubscriber;
import org.DesignPattern.subscriber.SubscriberWorker;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Topic {
    private final String name;
    private List<Message> messages;
    private Map<String, SubscriberWorker> subscribers = new ConcurrentHashMap<>();

    public Topic(String name) {
        this.name = name;
        messages = new ArrayList<>();
    }

    public synchronized void addMessage(Message message){
        messages.add(message);
        notifyAll();
    }
    public synchronized Message getMessage(int offset){
        if(offset<0 || offset>messages.size()){
            new ArrayIndexOutOfBoundsException("Invalid offset");
        }
        return messages.get(offset);
    }

    public void addSubscriber(SubscriberWorker worker) {
        subscribers.putIfAbsent("1",worker);
    }
    public int size(){
        return messages.size();
    }
}
