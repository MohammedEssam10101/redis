import storage.RedisStorage;

import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

public class CommandHandler {
    static private class ParsedCommand {
        public List<String> parts;
        public long byteLength;

        public ParsedCommand(List<String> parts, long byteLength) {
            this.parts = parts;
            this.byteLength = byteLength;
        }

        public List<String> getParts() {
            return parts;
        }

        public long getByteLength() {
            return byteLength;
        }
    }

    public static void handleCommand(BufferedReader clientInput, BufferedWriter clientOutput, RedisStorage storage, Info info, OutputStream outputStream, Boolean isMasterConnection){
        String line;
        ParsedCommand parsedCommandWithByteLength;
        try{
            while ((line = clientInput.readLine()) != null){
                if(line.startsWith("*")){
                    parsedCommandWithByteLength = respArrayParser(line, clientInput);
                    long commandByteLength = parsedCommandWithByteLength.getByteLength();
                    List<String> commandParts = parsedCommandWithByteLength.getParts();
                    String commandString = commandParts.getFirst().toUpperCase();
                    System.out.println("Received command: " + commandString + " ...");

                    ValidCommands command = ValidCommands.valueOf(commandString);
                    switch (command){
                        case ValidCommands.PING:
                            if(!isMasterConnection){
                                sendOutput(clientOutput, "PONG", RespType.SIMPLE_STRING);
                            } else {
                                info.incrementReplOffset(commandByteLength);
                                System.out.println("PING bytes: "+info.getReplOffset());
                            }
                            break;
                        case ValidCommands.ECHO:
                            String echoArgument = commandParts.get(1);
                            sendOutput(clientOutput, echoArgument, RespType.BULK_STRING);
                            break;
                        case ValidCommands.SET:
                            setCommand(commandParts, storage);
                            if(!isMasterConnection){ // return no response if propagating from master
                                sendOutput(clientOutput, "OK", RespType.SIMPLE_STRING);
                            } else {
                                info.incrementReplOffset(commandByteLength);
                            }
                            if(!info.replicasBufferedWriter.isEmpty()){ // propagate to all replicas
                                for(BufferedWriter replicaOutput : info.replicasBufferedWriter){
                                    sendRespArray(replicaOutput, replicaSetCommand(commandParts));
                                }
                            }
                            break;
                        case ValidCommands.GET:
                                String value = getCommand(commandParts, storage);
                                sendOutput(clientOutput, value, RespType.BULK_STRING);
                            break;
                        case ValidCommands.CONFIG:
                            String configArgument = commandParts.get(1);
                            if (configArgument.equalsIgnoreCase("GET")){ // CONFIG GET
                                List<String> listElements = configGetCommand(commandParts.get(2));
                                sendRespArray(clientOutput, listElements);
                            }
                            break;
                        case ValidCommands.KEYS:
                            List<String> results = keysCommand(commandParts, storage);
                            sendRespArray(clientOutput, results);
                            break;
                        case ValidCommands.INFO:
                            String infoString = infoCommand(commandParts, info);
                            sendOutput(clientOutput, infoString, RespType.BULK_STRING);
                            break;
                        case ValidCommands.REPLCONF:
                            replconfCommand(commandParts, clientOutput, info, isMasterConnection, commandByteLength);
                            break;
                        case ValidCommands.PSYNC:
                            String message = "FULLRESYNC " + info.getReplId() + " " + info.getReplOffset();
                            sendOutput(clientOutput, message, RespType.SIMPLE_STRING);
                            psyncCommand(commandParts, outputStream);
                            info.replicasBufferedWriter.add(clientOutput);
                            break;
                        default:
                            System.out.println("Unsupported command!");
                            break;
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            // If commandString does not match any enum constant name
            System.out.println("Unsupported command.");
        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }

    /* Client Input Parsing Method */
    private static ParsedCommand respArrayParser(String arrayHeaderLine, BufferedReader clientInput) throws IOException {
        long totalByteLength = 0;
        totalByteLength += arrayHeaderLine.getBytes().length + 2; // +2 for the \r\n that readLine() consumed

        int numOfElements = Integer.parseInt(arrayHeaderLine.substring(1)); // Remove '*' and parse number of elements
        List<String> elements = new ArrayList<>(numOfElements);

        for(int i = 0; i < numOfElements; i++){
            String bulkStringLengthLine = clientInput.readLine(); // Read bulk string length line (e.g., "$4")

            totalByteLength += bulkStringLengthLine.getBytes().length + 2; // +2 for the \r\n

            int length = Integer.parseInt(bulkStringLengthLine.substring(1)); // Remove '$' and parse number of characters
            char[] buffer = new char[length];
            int totalRead = 0;

            while(totalRead < length){
                int read = clientInput.read(buffer, totalRead, length - totalRead);
                totalRead += read;
            }
            String content = new String(buffer);
            elements.add(content);

            totalByteLength += content.getBytes().length; // Note: Use getBytes() to get accurate byte length, not char length

            // Reading and discarding the newline "\r\n" that follows the bulk string content
            String crlf = clientInput.readLine();
            if (crlf == null || !crlf.isEmpty()) { // Expect an empty line (just \r\n)
                // This check ensures it's indeed an empty line after content, otherwise malformed
                throw new IOException("Malformed RESP: Expected CRLF after bulk string content, got '" + crlf + "'");
            }
            totalByteLength += 2; // +2 for the \r\n that readLine() consumed for this empty line
        }

        return new ParsedCommand(elements, totalByteLength);
    }

    /* Client Output Methods */
    private static void sendRespArray(BufferedWriter clientOutput, List<String> arrayElements) throws IOException{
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

    private static void sendOutput(BufferedWriter clientOutput, String content, RespType type) throws IOException{
        final String newLine = "\r\n";
        switch (type) {
            case SIMPLE_STRING:
                clientOutput.write(type.getPrefix() + content + newLine);
                break;
            case BULK_STRING:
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

    private enum RespType{
        SIMPLE_STRING,
        BULK_STRING;

        public String getPrefix(){
            switch (this) {
                case SIMPLE_STRING: return "+";
                case BULK_STRING: return "$";
                default: return "";
            }
        }
    }

    /* Commands Implementation Methods */
    private static void setCommand(List<String> commandParts, RedisStorage storage){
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
    private static String getCommand(List<String> commandParts, RedisStorage storage){
        String key = commandParts.get(1);
        return storage.get(key);
    }
    private static List<String> configGetCommand(String argument){
        List<String> arrayElements = new ArrayList<>();
        switch(argument){
            case "dir":
                arrayElements.add("dir");
                arrayElements.add(Main.rdbDir);
                break;
            case "dbfilename":
                arrayElements.add("dbfilename");
                arrayElements.add(Main.rdbFilename);
                break;
            default:
                System.out.println("Unsupported CONFIG GET argument.");
        }
        return arrayElements;
    }
    private static List<String> keysCommand(List<String> commandParts, RedisStorage storage){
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
    private static String infoCommand(List<String> commandParts, Info info){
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
    private static void psyncCommand(List<String> commandParts, OutputStream outputStream) throws IOException {
        String replId = commandParts.get(1);
        String replOffset = commandParts.get(2);
        if(replId.equals("?") && replOffset.equals("-1")){
            byte[] content = HexFormat.of().parseHex("524544495330303131fa0972656469732d76657205372e322e30fa0a72656469732d62697473c040fa056374696d65c26d08bc65fa08757365642d6d656dc2b0c41000fa08616f662d62617365c000fff06e3bfec0ff5aa2");
            outputStream.write(("$" + content.length + "\r\n").getBytes());
            outputStream.write(content);
        }
    }
    private static void replconfCommand(List<String> commandParts, BufferedWriter clientOutput, Info info, Boolean isMasterConnection, long length) throws IOException{
        String argument = commandParts.get(1);
        switch(argument){
            case "GETACK":
                if(commandParts.get(2).equals("*")){
                    List<String> arrayParts = new ArrayList<>();
                    arrayParts.addAll(Arrays.asList("REPLCONF", "ACK", info.getReplOffset()));
                    sendRespArray(clientOutput, arrayParts);
                    if(isMasterConnection){
                        info.incrementReplOffset(length);
                    }
                }
                break;
            default:
                sendOutput(clientOutput, "OK", RespType.SIMPLE_STRING);
                break;
        }
    }

    private static List<String> replicaSetCommand(List<String> commandParts){
        String key = commandParts.get(1);
        String value = commandParts.get(2);
        // To send as resp array to replicas
        List<String> replicaSetCommandAsStringList = new ArrayList<>();
        replicaSetCommandAsStringList.add("SET");
        replicaSetCommandAsStringList.add(key);
        replicaSetCommandAsStringList.add(value);

        if (commandParts.size() > 4 && (commandParts.get(3).equalsIgnoreCase("EX") || commandParts.get(3).equalsIgnoreCase("PX"))) {

            replicaSetCommandAsStringList.add(commandParts.get(3)); // expiry argument
            replicaSetCommandAsStringList.add(commandParts.get(4)); // expiry value
        }
        return replicaSetCommandAsStringList;
    }
}
