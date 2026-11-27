package org.DesignPattern.subscriber;

import org.DesignPattern.entity.Message;

public interface ISubscriber {
    void consume(Message msg);
}
