import storage.RDBReader;
import storage.RedisStorage;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {
    private static final String DEFAULT_RDB_DIR = "/tmp/redis-files";
    private static final String DEFAULT_RDB_FILENAME = "dump.rdb";
    static String rdbDir = DEFAULT_RDB_DIR;
    static String rdbFilename = DEFAULT_RDB_FILENAME;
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
             BufferedWriter slaveOutput = new BufferedWriter(new OutputStreamWriter(slaveSocket.getOutputStream()));
             BufferedReader slaveInput = new BufferedReader(new InputStreamReader(slaveSocket.getInputStream()));
             InputStream slaveInputStream = slaveSocket.getInputStream();

             // (1/3) handshake
             slaveOutput.write("*1\r\n$4\r\nPING\r\n");
             slaveOutput.flush();
             if(!slaveInput.readLine().equals("+PONG")){
                 throw new RuntimeException("Stage one of handshake failed!");
             }
             // (2/3) handshake
             slaveOutput.write("*3\r\n$8\r\nREPLCONF\r\n$14\r\nlistening-port\r\n$4\r\n" + port + "\r\n");
             slaveOutput.flush();
             if(!slaveInput.readLine().equals("+OK")){
                 throw new RuntimeException("Stage two of handshake failed!");
             }
             slaveOutput.write("*3\r\n$8\r\nREPLCONF\r\n$4\r\ncapa\r\n$6\r\npsync2\r\n");
             slaveOutput.flush();
             if(!slaveInput.readLine().equals("+OK")){
                 throw new RuntimeException("Stage two of handshake failed!");
             }
             // (3/3) handshake
             slaveOutput.write("*3\r\n$5\r\nPSYNC\r\n$1\r\n?\r\n$2\r\n-1\r\n");
             slaveOutput.flush();
             // Read FULLRESYNC response
             String fullResyncResponse = slaveInput.readLine();
             System.out.println("Received FULLRESYNC: " + fullResyncResponse);

             // Read and consume the RDB file
             // Format: $<length>\r\n<binary data>
             String rdbHeader = slaveInput.readLine();
             if(rdbHeader != null && rdbHeader.startsWith("$")) {
                 int rdbLength = Integer.parseInt(rdbHeader.substring(1));
                 System.out.println("RDB file length: " + rdbLength);

                 // Read the exact number of bytes for the RDB file
                 byte[] rdbData = new byte[rdbLength];
                 int totalRead = 0;
                 while (totalRead < rdbLength) {
                     int bytesRead = slaveInputStream.read(rdbData, totalRead, rdbLength - totalRead);
                     if (bytesRead == -1) {
                         throw new RuntimeException("Unexpected end of stream while reading RDB file");
                     }
                     totalRead += bytesRead;
                 }
                 System.out.println("RDB file consumed: " + totalRead + " bytes");
             }

             new Thread( () -> handleClient(slaveSocket, storage, info, true) ).start();
         }

         while (true){
             // Waiting for connection from client.
             Socket clientSocket = serverSocket.accept();

             System.out.println("New client connected successfully!");

             new Thread( () -> handleClient(clientSocket, storage, info, false) ).start();
         }
       } catch (IOException e) {
         System.out.println("IOException: " + e.getMessage());
       }
  }

  private static void handleClient(Socket clientSocket, RedisStorage storage, Info info, Boolean isMasterConnection){
      try{
          BufferedReader clientInput = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
          BufferedWriter clientOutput = new BufferedWriter(new OutputStreamWriter(clientSocket.getOutputStream()));
          OutputStream outputStream = clientSocket.getOutputStream();

          CommandHandler.handleCommand(clientSocket, clientInput, clientOutput, storage, info, outputStream, isMasterConnection);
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
