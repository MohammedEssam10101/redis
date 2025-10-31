package utils;

import java.io.BufferedWriter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Channels {
    private static Map<String, Set<BufferedWriter>> channelsAndTheirSubscribers = new HashMap<>();


    public void addChannel(String channel, BufferedWriter subscriber){
        if(channelsAndTheirSubscribers.isEmpty() || !channelsAndTheirSubscribers.containsKey(channel)){
            channelsAndTheirSubscribers.put(channel, new HashSet<>());
        }
        addSubscriber(channel, subscriber);
    }

    private void addSubscriber(String channel, BufferedWriter newSubscriber){
        if(channelsAndTheirSubscribers.containsKey(channel)){
            Set<BufferedWriter> subscribers = channelsAndTheirSubscribers.get(channel);
            if(!subscribers.contains(newSubscriber)){
                subscribers.add(newSubscriber);
            }
        }
    }

    public int getSubscribersCount(String channel){
        int numOfSubscribers = 0;
        if(channelsAndTheirSubscribers.containsKey(channel)){
            Set<BufferedWriter> subscribers = channelsAndTheirSubscribers.get(channel);
            numOfSubscribers = subscribers.size();
        }
        return numOfSubscribers;
    }

    public static void publish(String channel, String message){
        // publish a message
    }

}
