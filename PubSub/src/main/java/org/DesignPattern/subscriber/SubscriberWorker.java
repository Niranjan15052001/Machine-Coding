package org.DesignPattern.subscriber;

import org.DesignPattern.core.Topic;
import org.DesignPattern.entity.Message;

import java.util.concurrent.atomic.AtomicInteger;

public class SubscriberWorker implements Runnable{
    private final Topic topic;
    private final ISubscriber subscriber;
    private AtomicInteger offset;
    private volatile Boolean isRunning = true;

    public SubscriberWorker(ISubscriber subscriber, Topic topic, int offset) {
        this.subscriber = subscriber;
        this.topic = topic;
        this.offset = new AtomicInteger(offset);
    }

    @Override
    public void run() {
        try {
            while (isRunning) {
                int current;
                Message msg;
                synchronized (topic) {
                    while (isRunning && offset.get()>= topic.size()) {
                        topic.wait();
                    }
                    current = offset.get();
                    msg = topic.getMessage(current);
                }
                subscriber.consume(msg);
                offset.compareAndExchange(current, current+1);
            }
        }catch (Exception e){
            System.out.println("exception is caught");
        }
    }

}
