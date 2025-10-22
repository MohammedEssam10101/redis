import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Main {
  public static void main(String[] args){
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

          String line;
          HashMap<String, valueWithExpiry> map = new HashMap<>();
          while ((line = clientInput.readLine()) != null){
              if(line.startsWith("*")){
                  List<String> commandParts = respArrayParser(line, clientInput);
                  String command = commandParts.getFirst().toUpperCase();
                  System.out.println("Received command: " + command);

                  if(command.equals("PING")){
                      sendOutput(clientOutput, "PONG", RespType.SIMPLE_STRING);
                  } else if(command.equals("ECHO")){
                      String echoArgument = commandParts.get(1);
                      sendOutput(clientOutput, echoArgument, RespType.BULK_STRING);
                  } else if(command.equals("SET")) {
                      String key = commandParts.get(1);
                      String value = commandParts.get(2);
                      if (commandParts.size() > 4 && commandParts.get(3).equalsIgnoreCase("EX")) {
                          Long expiry = Long.parseLong(commandParts.get(4));
                          map.put(key, new valueWithExpiry(value, System.currentTimeMillis() + expiry * 1000L));
                      } else if (commandParts.size() > 4 && commandParts.get(3).equalsIgnoreCase("PX")) {
                          Long expiry = Long.parseLong(commandParts.get(4));
                          map.put(key, new valueWithExpiry(value, System.currentTimeMillis() + expiry));
                      } else {
                          map.put(key, new valueWithExpiry(value));
                      }
                      sendOutput(clientOutput, "OK", RespType.SIMPLE_STRING);
                  } else if(command.equals("GET")) {
                      String key = commandParts.get(1);
                      String value;
                      if (!map.get(key).isExpired()) {
                          value = map.get(key).getValue();
                      } else {
                          value = null; // This will send a null bulk string in sendOutput method
                      }
                      sendOutput(clientOutput, value, RespType.BULK_STRING);
                  } else {
                      System.out.println("Unsupported command!");
                  }
              }
          }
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

  private static List<String> respArrayParser(String arrayHeaderLine, BufferedReader clientInput) throws IOException{
      int numOfElements = Integer.parseInt(arrayHeaderLine.substring(1)); // Remove '*' and parse number of elements
      List<String> elements = new ArrayList<>(numOfElements);

      for(int i = 0; i < numOfElements; i++){
          String bulkStringLengthLine = clientInput.readLine(); // Read bulk string length line (e.g., "$4")

          int length = Integer.parseInt(bulkStringLengthLine.substring(1)); // Remove '$' and parse number of characters
          char[] buffer = new char[length];
          int totalRead = 0;

          while(totalRead < length){
              int read = clientInput.read(buffer, totalRead, length - totalRead);
              totalRead += read;
          }
          elements.add(new String(buffer));

          // Reading and discarding the newline "\r\n" that follows the bulk string content
          String crlf = clientInput.readLine();
          if (crlf == null || !crlf.isEmpty()) { // Expect an empty line (just \r\n)
              // This check ensures it's indeed an empty line after content, otherwise malformed
              throw new IOException("Malformed RESP: Expected CRLF after bulk string content, got '" + crlf + "'");
          }
      }

      return elements;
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
}
