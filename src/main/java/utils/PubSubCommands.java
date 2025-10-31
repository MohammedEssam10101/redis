package utils;

import java.io.BufferedWriter;
import java.io.IOException;

public class PubSubCommands {
    public static void subscribeCommand(BufferedWriter clientOutput, String command, String channel, int numOfSubscribedChennels) throws IOException {
        Output.sendSubscribeResponse(clientOutput, command, channel, numOfSubscribedChennels);
    }
}
