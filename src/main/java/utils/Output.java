package utils;

import enums.RespType;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.Buffer;
import java.util.List;

public class Output {
    /* Client Output Methods */
    public static void sendRespArray(BufferedWriter clientOutput, List<String> arrayElements) throws IOException {
        final String newLine = "\r\n";
        if(arrayElements != null){
            clientOutput.write("*" + arrayElements.size() + newLine);
            for(String stringElement : arrayElements){
                clientOutput.write(RespType.BULK_STRING.getPrefix() + stringElement.length() + newLine);
                clientOutput.write(stringElement + newLine);
            }
            clientOutput.flush();
        }
    }

    public static void sendOutput(BufferedWriter clientOutput, String content, RespType type) throws IOException{
        final String newLine = "\r\n";
        switch (type) {
            case RespType.BULK_STRING:
                if(content != null){
                    clientOutput.write(type.getPrefix() + content.length() + newLine);
                    clientOutput.write(content + newLine);
                } else {
                    clientOutput.write(type.getPrefix() + -1 + newLine);
                }
                break;
            default:
                clientOutput.write(type.getPrefix() + content + newLine);
                break;
        }
        clientOutput.flush();
    }

    public static void sendSubscribeResponse(BufferedWriter clientOutput, String channel, int numOfSubscribedChannels) throws IOException {
        final String newLine = "\r\n";
        final String command = "subscribe";
        String response = "";
        response += "*3" + newLine;
        response += "$" + command.length() + newLine + command + newLine;
        response += "$" + channel.length() + newLine + channel + newLine;
        response += ":" + numOfSubscribedChannels + newLine;
        System.out.println("Subscribe response: " + response);

        clientOutput.write(response);
        clientOutput.flush();
    }
}
