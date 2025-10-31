package utils;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.List;

public class PubSubCommands {
    public static void subscribeCommand(BufferedWriter clientOutput, List<String> commandParts, Info info, SubscriptionInfo subInfo) throws IOException {
        String command = commandParts.get(0).toLowerCase();
        String channel = commandParts.get(1);

        subInfo.setSubscribeMode(true);

        if(!subInfo.getSubscribedChannels().contains(channel)){
            subInfo.addSubscribedChannel(channel);
            subInfo.incrementNumOfSubscribedChannels();
            // Add the Channel and the Client subscribe to
        }

        int numOfSubscribedChennels = subInfo.getNumOfSubscribedChannels();

        info.channels.addChannel(channel, clientOutput);

        Output.sendSubCommandResponse(clientOutput, command, channel, numOfSubscribedChennels);
    }

    public static void publishCommand(BufferedWriter clientOutput, List<String> commandParts, Info info) throws IOException {
        String channel = commandParts.get(1);
        String message = commandParts.get(2);

        info.channels.publish(channel, message);

        String response = ":" + info.channels.getSubscribersCount(channel) + "\r\n";
        clientOutput.write(response);
        clientOutput.flush();
    }

    public static void unsubscribeCommand(BufferedWriter subscriber, List<String> commandParts,
                                          Info info, SubscriptionInfo subInfo) throws IOException {
        String command = commandParts.get(0).toLowerCase();
        String channel = commandParts.get(1);
        // remove subscriber from subscribers list
        info.channels.unsubscribe(channel, subscriber);

        // remove channel from subscribed channels
        if(subInfo.getSubscribedChannels().contains(channel)){
            subInfo.removeChannel(channel);
        }
        int numOfSubscribedChennels = subInfo.getNumOfSubscribedChannels();
        Output.sendSubCommandResponse(subscriber, command, channel, numOfSubscribedChennels);
    }
}
