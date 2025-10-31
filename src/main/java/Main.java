import storage.RDBReader;
import storage.RedisStorage;
import utils.Info;
import utils.PubSubCommands;
import utils.ReplicaUtil;
import utils.SubscriptionInfo;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {
    private static final String DEFAULT_RDB_DIR = "/tmp/redis-files";
    private static final String DEFAULT_RDB_FILENAME = "dump.rdb";
    private static String rdbDir = DEFAULT_RDB_DIR;
    private static String rdbFilename = DEFAULT_RDB_FILENAME;
    private static final int DEFAULT_PORT = 6379;
    static int port = DEFAULT_PORT;
    static String role = "master";
    static String masterHost;
    static int masterPort;

  public static void main(String[] args){
       parseArguments(args);
       Info info = new Info(role);
       RedisStorage storage = new RedisStorage();
       RDBReader.loadFromFile(rdbDir, rdbFilename, storage);
       ServerSocket serverSocket = null;

       try {
         serverSocket = new ServerSocket(port);

         // Since the tester restarts the program quite often, setting SO_REUSEADDR
         // ensures that we don't run into 'Address already in use' errors
         serverSocket.setReuseAddress(true);

         if(!role.equals("master")){
             Socket slaveSocket = new Socket(masterHost, masterPort);
             info.setMasterPort(masterPort);
             // Use raw streams for handshake to avoid BufferedReader issues with binary RDB data
             InputStream input = slaveSocket.getInputStream();
             OutputStream output = slaveSocket.getOutputStream();

             // Initiate handshake
             ReplicaUtil.startHandshake(input, output, port);

             // Creating BufferedReader/Writer for commands
             BufferedReader slaveInput = new BufferedReader(new InputStreamReader(input));
             BufferedWriter slaveOutput = new BufferedWriter(new OutputStreamWriter(output));

             System.out.println("Starting command handler thread...");
             SubscriptionInfo subInfo = new SubscriptionInfo();

             new Thread( () ->{
                 CommandHandler.handleCommand(slaveInput, slaveOutput, storage, info, output, true, subInfo);
             }).start();
         }

         while (true){
             // Waiting for connection from client.
             Socket clientSocket = serverSocket.accept();

             System.out.println("New client connected successfully!");
             SubscriptionInfo subInfo = new SubscriptionInfo();

             new Thread( () -> handleClient(clientSocket, storage, info, false, subInfo) ).start();
         }
       } catch (IOException e) {
         System.out.println("IOException: " + e.getMessage());
       }
  }

  private static void handleClient(Socket clientSocket, RedisStorage storage, Info info,
                                   Boolean isMasterConnection, SubscriptionInfo subInfo){
      try{
          BufferedReader clientInput = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
          BufferedWriter clientOutput = new BufferedWriter(new OutputStreamWriter(clientSocket.getOutputStream()));
          OutputStream outputStream = clientSocket.getOutputStream();

          CommandHandler.handleCommand(clientInput, clientOutput, storage, info, outputStream, isMasterConnection, subInfo);
      } catch (IOException e) {
          System.out.println("IOException: " + e.getMessage());
      } finally {
          try {
              if (clientSocket != null) {
                  clientSocket.close();
              }
          } catch (IOException e) {
              System.out.println("IOException: " + e.getMessage());
          }
      }
  }

  private static void parseArguments(String[] args){
      for(int i = 0; i < args.length; i++){
          switch(args[i]){
              case "--dir":
                  if(i + 1 < args.length){
                      rdbDir = args[i+1];
                      i++;
                  }
                  break;
              case "--dbfilename":
                  if(i + 1 < args.length){
                      rdbFilename = args[i+1];
                      i++;
                  }
                  break;
              case "--port":
                  if(i + 1 < args.length){
                      port = Integer.parseInt(args[i+1]);
                      i++;
                  }
                  break;
              case "--replicaof":
                  if(i+1 < args.length){
                      role = "slave";
                      String[] masterServer = args[i+1].split(" ");
                      masterHost = masterServer[0];
                      masterPort = Integer.parseInt(masterServer[1]);
                      i++;
                  }
                  break;
              default:
                  System.out.println("Unsupported argument");
                  break;
          }
      }
  }
}
