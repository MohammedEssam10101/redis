package utils;

import storage.ParsedCommand;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class Utils {

    public static String readUntilCRLF(InputStream input) throws IOException {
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

    /* Client Input Parsing Method */
    public static ParsedCommand respArrayParser(String arrayHeaderLine, BufferedReader clientInput) throws IOException {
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
