package utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import static utils.Utils.readUntilCRLF;

public class ReplicaUtil {
    public static List<String> replicaSetCommand(List<String> commandParts){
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

    public static void startHandshake(InputStream input, OutputStream output, int port) throws IOException {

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

    }
}
