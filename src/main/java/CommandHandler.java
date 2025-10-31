import enums.RespType;
import enums.ValidCommands;
import utils.*;
import storage.ParsedCommand;
import storage.RedisStorage;

import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class CommandHandler {
    private static final Set<ValidCommands> ALLOWED_SUBSCRIBED_MODE_COMMANDS = Set.of(ValidCommands.SUBSCRIBE, ValidCommands.PING, ValidCommands.UNSUBSCRIBE, ValidCommands.PUNSUBSCRIBE, ValidCommands.PSUBSCRIBE, ValidCommands.QUIT);

    public static void handleCommand(BufferedReader clientInput, BufferedWriter clientOutput,
                                     RedisStorage storage, Info info, OutputStream outputStream,
                                     Boolean isMasterConnection, SubscriptionInfo subInfo){
        String line;
        ParsedCommand parsedCommandWithByteLength;
        try{
            ValidCommands prevCommand = null;
            while ((line = clientInput.readLine()) != null){
                if(line.startsWith("*")){
                    parsedCommandWithByteLength = Utils.respArrayParser(line, clientInput);
                    long commandByteLength = parsedCommandWithByteLength.getByteLength();
                    List<String> commandParts = parsedCommandWithByteLength.getParts();
                    String commandString = commandParts.getFirst().toUpperCase();
                    System.out.println("Received command: " + commandString + " ...");

                    ValidCommands command = ValidCommands.valueOf(commandString);

                    if(subInfo.inSubscribeMode() && !ValidCommands.allowedInSubscribeMode(command, ALLOWED_SUBSCRIBED_MODE_COMMANDS)){
                        String errorMessage = "ERR Can't execute '" + commandString.toLowerCase() + "': only (P|S)SUBSCRIBE / (P|S)UNSUBSCRIBE / PING / QUIT / RESET are allowed in this context ";
                        Output.sendOutput(clientOutput, errorMessage, RespType.ERROR);
                    } else {
                        switch (command){
                            case ValidCommands.PING:
                                if(!isMasterConnection){
                                    if(subInfo.inSubscribeMode()){
                                        List<String> response = new ArrayList<>(Arrays.asList("pong", ""));
                                        Output.sendRespArray(clientOutput, response);
                                    } else {
                                        Output.sendOutput(clientOutput, "PONG", RespType.SIMPLE_STRING);
                                    }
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
                                if(!info.noConnectedReplicas()){ // propagate to all replicas
                                    for(BufferedWriter replicaOutput : info.getConnectedReplicas()){
                                        Output.sendRespArray(replicaOutput, ReplicaUtil.replicaSetCommand(commandParts));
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
                                info.addConnectedReplica(clientOutput);
                                break;
                            case ValidCommands.WAIT:
                                String connectedReplicas = String.valueOf(Commands.waitCommand(commandParts, info, prevCommand));
                                Output.sendOutput(clientOutput, connectedReplicas, RespType.INTEGER);
                                break;
                            case ValidCommands.SUBSCRIBE:
                                PubSubCommands.subscribeCommand(clientOutput, commandParts, info, subInfo);
                                break;
                            case ValidCommands.PUBLISH:
                                PubSubCommands.publishCommand(clientOutput, commandParts, info);
                                break;
                            case ValidCommands.UNSUBSCRIBE:
                                PubSubCommands.unsubscribeCommand(clientOutput, commandParts, info, subInfo);
                                break;
                            default:
                                System.out.println("Unsupported command!");
                                break;
                        }
                    }
                    prevCommand = command;
                }
            }
        } catch (IllegalArgumentException e) {
            // If commandString does not match any enum constant name
            System.out.println("Unsupported command.");
        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        } catch (InterruptedException e) {
            System.out.println("InterruptedException: " + e.getMessage());
        }
    }
}
