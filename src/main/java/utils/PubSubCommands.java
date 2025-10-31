package utils;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.List;

public class PubSubCommands {
    public static void subscribeCommand(BufferedWriter clientOutput, List<String> commandParts, SubscriptionInfo subInfo) throws IOException {
        String channel = commandParts.get(1);

        subInfo.setSubscribeMode(true);

        if(!subInfo.getSubscribedChannels().contains(channel)){
            subInfo.addSubscribedChannel(channel);
            subInfo.incrementNumOfSubscribedChannels();
        }

        int numOfSubscribedChennels = subInfo.getNumOfSubscribedChannels();

        Output.sendSubscribeResponse(clientOutput, channel, numOfSubscribedChennels);
    }
}
