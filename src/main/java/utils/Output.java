package utils;

import enums.RespType;

import java.io.BufferedWriter;
import java.io.IOException;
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
            case RespType.SIMPLE_STRING:
                clientOutput.write(type.getPrefix() + content + newLine);
                break;
            case RespType.BULK_STRING:
                if(content != null){
                    clientOutput.write(type.getPrefix() + content.length() + newLine);
                    clientOutput.write(content + newLine);
                } else {
                    clientOutput.write(type.getPrefix() + -1 + newLine);
                }
                break;
        }
        clientOutput.flush();
    }
}
