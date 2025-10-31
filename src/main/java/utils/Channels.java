package utils;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.Buffer;
import java.util.*;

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

    public static void publish(String channel, String message) throws IOException {
        List<String> messageRespArray = new ArrayList<>(Arrays.asList("message", channel, message));

        Set<BufferedWriter> subscribers = channelsAndTheirSubscribers.get(channel);
        for(BufferedWriter subscriber : subscribers){
            Output.sendRespArray(subscriber, messageRespArray);
        }
    }

    public static void unsubscribe(String channel, BufferedWriter subscriber){
        if(channelsAndTheirSubscribers.containsKey(channel)){
            Set<BufferedWriter> subscribers = channelsAndTheirSubscribers.get(channel);

            if(subscribers.contains(subscriber)){
                subscribers.remove(subscriber);
            }
        }
    }

}
