package utils;

import java.util.ArrayList;
import java.util.List;

public class Util {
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
}
