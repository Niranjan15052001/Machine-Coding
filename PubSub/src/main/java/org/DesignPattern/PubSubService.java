package org.DesignPattern;

import org.DesignPattern.core.Publisher;
import org.DesignPattern.core.Topic;
import org.DesignPattern.entity.Message;
import org.DesignPattern.subscriber.ISubscriber;
import org.DesignPattern.subscriber.SubscriberWorker;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PubSubService {
    private Map<String, Topic> topics = new ConcurrentHashMap<>();

    private static final PubSubService service = new PubSubService();

    private PubSubService(){}

    public static PubSubService getInstance(){
        return service;
    }
    public Topic createTopic(String name){
        if(topics.containsKey(name)){
           throw  new RuntimeException("Topic is already present");
        }
        return topics.putIfAbsent(name, new Topic(name));
    }
    public void publish(String topicName, Message message){
        if(!topics.containsKey(topicName)){
           throw new RuntimeException("Topic is already present");

        }
        Topic topic = topics.get(topicName);
        topic.addMessage(message);
    }

    public void subscribe(String topicName, ISubscriber subscriber){
        Topic topic  = topics.get(topicName);
        SubscriberWorker subscriberWorker = new SubscriberWorker(subscriber,topic,0);
        topic.addSubscriber(subscriberWorker);
        new Thread(subscriberWorker).start();
    }
}
