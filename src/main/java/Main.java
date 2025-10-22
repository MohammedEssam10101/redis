import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

public class Main {
    private static final String DEFAULT_RDB_DIR = "/tmp/redis-files";
    private static final String DEFAULT_RDB_FILENAME = "dump.rdb";
    static String rdbDir;
    static String rdbFilename;

  public static void main(String[] args){
       parseArguments(args);
       ServerSocket serverSocket = null;
       int port = 6379;
       try {
         serverSocket = new ServerSocket(port);

         // Since the tester restarts the program quite often, setting SO_REUSEADDR
         // ensures that we don't run into 'Address already in use' errors
         serverSocket.setReuseAddress(true);

         while (true){
             // Waiting for connection from client.
             Socket clientSocket = serverSocket.accept();

             System.out.println("New client connected successfully!");

             new Thread( () -> handleClient(clientSocket) ).start();
         }
       } catch (IOException e) {
         System.out.println("IOException: " + e.getMessage());
       }
  }

  private static void handleClient(Socket clientSocket){
      try{
          BufferedReader clientInput = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
          BufferedWriter clientOutput = new BufferedWriter(new OutputStreamWriter(clientSocket.getOutputStream()));

          HashMap<String, valueWithExpiry> map = new HashMap<>();

          CommandHandler.handleCommand(clientInput, clientOutput, map);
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
              default:
                  System.out.println("Unsupported argument");
          }
      }
  }
}
