package org.DesignPattern.subscriber;

import org.DesignPattern.entity.Message;

public class Subscriber implements ISubscriber{

    @Override
    public void consume(Message msg) {
        System.out.println("Consume message" + msg.toString());
    }
}
