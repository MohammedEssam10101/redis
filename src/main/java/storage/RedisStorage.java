package storage;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class RedisStorage {
    public final ConcurrentHashMap<String, ValueWithExpiry> map = new ConcurrentHashMap<>();

    public void set(String key, String value){
        map.put(key, new ValueWithExpiry(value));
    }
    public void set(String key, String value, Long expiry){
        map.put(key, new ValueWithExpiry(value, expiry));
    }

    public String get(String key){
        ValueWithExpiry valueObject =  map.get(key);

        if(valueObject != null && !valueObject.isExpired()){
            return valueObject.getValue();
        } else {
            return null;
        }
    }
    public List<String> getKeys(){
        List<String> keys = new ArrayList<>(map.keySet());

        keys.removeIf(key -> {
            ValueWithExpiry valueObject =  map.get(key);
            return valueObject != null && valueObject.isExpired();
        });

        return keys;
    }
}
