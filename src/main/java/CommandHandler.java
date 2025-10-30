import enums.RespType;
import enums.ValidCommands;
import utils.Commands;
import utils.Info;
import utils.Output;
import utils.Util;
import storage.ParsedCommand;
import storage.RedisStorage;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class CommandHandler {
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
                                Output.sendOutput(clientOutput, "PONG", RespType.SIMPLE_STRING);
                            } else {
                                info.incrementReplOffset(commandByteLength);
                            }
                            break;
                        case ValidCommands.ECHO:
                            String echoArgument = commandParts.get(1);
                            Output.sendOutput(clientOutput, echoArgument, RespType.BULK_STRING);
                            break;
                        case ValidCommands.SET:
                            Commands.setCommand(commandParts, storage);
                            if(!isMasterConnection){ // return no response if propagating from master
                                Output.sendOutput(clientOutput, "OK", RespType.SIMPLE_STRING);
                            } else {
                                info.incrementReplOffset(commandByteLength);
                            }
                            if(!info.replicasBufferedWriter.isEmpty()){ // propagate to all replicas
                                for(BufferedWriter replicaOutput : info.replicasBufferedWriter){
                                    Output.sendRespArray(replicaOutput, Util.replicaSetCommand(commandParts));
                                }
                            }
                            break;
                        case ValidCommands.GET:
                                String value = Commands.getCommand(commandParts, storage);
                            Output.sendOutput(clientOutput, value, RespType.BULK_STRING);
                            break;
                        case ValidCommands.CONFIG:
                            String configArgument = commandParts.get(1);
                            if (configArgument.equalsIgnoreCase("GET")){ // CONFIG GET
                                List<String> listElements = Commands.configGetCommand(commandParts.get(2));
                                Output.sendRespArray(clientOutput, listElements);
                            }
                            break;
                        case ValidCommands.KEYS:
                            List<String> results = Commands.keysCommand(commandParts, storage);
                            Output.sendRespArray(clientOutput, results);
                            break;
                        case ValidCommands.INFO:
                            String infoString = Commands.infoCommand(commandParts, info);
                            Output.sendOutput(clientOutput, infoString, RespType.BULK_STRING);
                            break;
                        case ValidCommands.REPLCONF:
                            Commands.replconfCommand(commandParts, clientOutput, info, isMasterConnection, commandByteLength);
                            break;
                        case ValidCommands.PSYNC:
                            String message = "FULLRESYNC " + info.getReplId() + " " + info.getReplOffset();
                            Output.sendOutput(clientOutput, message, RespType.SIMPLE_STRING);
                            Commands.psyncCommand(commandParts, outputStream);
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
}
