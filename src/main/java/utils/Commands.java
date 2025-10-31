package utils;

import enums.RespType;
import enums.ValidCommands;
import storage.RDBReader;
import storage.RedisStorage;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

public class Commands {
    /* Commands Implementation Methods */
    public static void setCommand(List<String> commandParts, RedisStorage storage){
        String key = commandParts.get(1);
        String value = commandParts.get(2);
        if (commandParts.size() > 4 && commandParts.get(3).equalsIgnoreCase("EX")) {
            Long expiry = Long.parseLong(commandParts.get(4));
            storage.set(key, value, System.currentTimeMillis() + expiry * 1000L);
        } else if (commandParts.size() > 4 && commandParts.get(3).equalsIgnoreCase("PX")) {
            Long expiry = Long.parseLong(commandParts.get(4));
            storage.set(key, value, System.currentTimeMillis() + expiry);
        } else {
            storage.set(key, value);
        }
    }
    public static String getCommand(List<String> commandParts, RedisStorage storage){
        String key = commandParts.get(1);
        return storage.get(key);
    }
    public static List<String> configGetCommand(String argument){
        List<String> arrayElements = new ArrayList<>();
        switch(argument){
            case "dir":
                arrayElements.add("dir");
                arrayElements.add(RDBReader.getRdbDir());
                break;
            case "dbfilename":
                arrayElements.add("dbfilename");
                arrayElements.add(RDBReader.getRdbFilename());
                break;
            default:
                System.out.println("Unsupported CONFIG GET argument.");
        }
        return arrayElements;
    }
    public static List<String> keysCommand(List<String> commandParts, RedisStorage storage){
        String keysArgument = commandParts.get(1);
        List<String> results = new ArrayList<>();

        if(keysArgument != null){
            switch(keysArgument){
                case "*":
                    results = storage.getKeys();
                    break;
                default:
                    System.out.println("Unsupported argument for 'KEYS' command");
                    break;
            }
        }
        return results;
    }
    public static String infoCommand(List<String> commandParts, Info info){
        String infoArgument = commandParts.get(1);
        String infoString = null;
        switch(infoArgument){
            case "replication":
                infoString = info.replicationInfo();
                return infoString;
            default:
                System.out.println("Unsupported argument for INFO command");
                break;
        }
        return infoString;
    }
    public static void psyncCommand(List<String> commandParts, OutputStream outputStream) throws IOException {
        String replId = commandParts.get(1);
        String replOffset = commandParts.get(2);
        if(replId.equals("?") && replOffset.equals("-1")){
            byte[] content = HexFormat.of().parseHex("524544495330303131fa0972656469732d76657205372e322e30fa0a72656469732d62697473c040fa056374696d65c26d08bc65fa08757365642d6d656dc2b0c41000fa08616f662d62617365c000fff06e3bfec0ff5aa2");
            outputStream.write(("$" + content.length + "\r\n").getBytes());
            outputStream.write(content);
        }
    }
    public static void replconfCommand(List<String> commandParts, BufferedWriter clientOutput, Info info, Boolean isMasterConnection, long length) throws IOException{
        String argument = commandParts.get(1);
        switch(argument){
            case "GETACK":
                if(commandParts.get(2).equals("*")){
                    List<String> arrayParts = new ArrayList<>();
                    arrayParts.addAll(Arrays.asList("REPLCONF", "ACK", info.getReplOffset()));
                    Output.sendRespArray(clientOutput, arrayParts);
                    if(isMasterConnection){
                        info.incrementReplOffset(length);
                    }
                }
                break;
            case "ACK":
                info.incrementACKsReceived();
                break;
            default:
                Output.sendOutput(clientOutput, "OK", RespType.SIMPLE_STRING);
                break;
        }
    }
    public static int waitCommand(List<String> commandParts, Info info, ValidCommands prevCommand) throws IOException, InterruptedException {
        int connectedReplicas = 0;

        int requestedReplicas = Integer.parseInt(commandParts.get(1));
        long timeout = Long.parseLong(commandParts.get(2));

        if(prevCommand != ValidCommands.SET){
            connectedReplicas = info.getNumberOfConnectedReplicas();
        } else {
            List<String> replconfGetackCommandParts = new ArrayList<>(Arrays.asList("REPLCONF", "GETACK", "*"));
            for(BufferedWriter replica : info.getConnectedReplicas()){
                Output.sendRespArray(replica, replconfGetackCommandParts);
            }

            Thread.sleep(timeout);

            connectedReplicas = Math.min(requestedReplicas, info.getNumberOfACKsReceived());
            info.setNumberOfACKsReceived(0);
        }
        return connectedReplicas;
    }
}
