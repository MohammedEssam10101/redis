import storage.RDBReader;
import storage.RedisStorage;
import utils.Info;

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

             // (1/3) handshake
             output.write("*1\r\n$4\r\nPING\r\n".getBytes());
             output.flush();
             readUntilCRLF(input); // Read +PONG\r\n

             // (2/3) handshake
             output.write(("*3\r\n$8\r\nREPLCONF\r\n$14\r\nlistening-port\r\n$4\r\n" + port + "\r\n").getBytes());
             output.flush();
             readUntilCRLF(input); // Read +OK\r\n

             output.write("*3\r\n$8\r\nREPLCONF\r\n$4\r\ncapa\r\n$6\r\npsync2\r\n".getBytes());
             output.flush();
             readUntilCRLF(input); // Read +OK\r\n

             // (3/3) handshake
             output.write("*3\r\n$5\r\nPSYNC\r\n$1\r\n?\r\n$2\r\n-1\r\n".getBytes());
             output.flush();

             // Read FULLRESYNC response
             String fullResync = readUntilCRLF(input);
             System.out.println("Received: " + fullResync);

             // Read RDB header
             String rdbHeader = readUntilCRLF(input);
             System.out.println("RDB header: " + rdbHeader);

             // Skip RDB data
             if(rdbHeader.startsWith("$")){
                 int rdbLength = Integer.parseInt(rdbHeader.substring(1));
                 System.out.println("Skipping " + rdbLength + " bytes of RDB data");

                 byte[] buffer = new byte[4096];
                 int remaining = rdbLength;
                 while(remaining > 0){
                     int toRead = Math.min(remaining, buffer.length);
                     int bytesRead = input.read(buffer, 0, toRead);
                     if(bytesRead == -1) break;
                     remaining -= bytesRead;
                 }
                 System.out.println("RDB data skipped");
             }

             // NOW create BufferedReader/Writer for commands
             BufferedReader slaveInput = new BufferedReader(new InputStreamReader(input));
             BufferedWriter slaveOutput = new BufferedWriter(new OutputStreamWriter(output));

             System.out.println("Starting command handler thread...");

             new Thread( () ->{
                 CommandHandler.handleCommand(slaveInput, slaveOutput, storage, info, output, true);
             }).start();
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

          CommandHandler.handleCommand(clientInput, clientOutput, storage, info, outputStream, isMasterConnection);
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
    private static String readUntilCRLF(InputStream input) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int prev = -1;
        int current;

        while((current = input.read()) != -1){
            buffer.write(current);
            if(prev == '\r' && current == '\n'){
                break;
            }
            prev = current;
        }

        String result = buffer.toString();
        // Remove trailing \r\n
        if(result.endsWith("\r\n")){
            result = result.substring(0, result.length() - 2);
        }
        return result;
    }
}
