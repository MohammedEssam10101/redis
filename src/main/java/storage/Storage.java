package storage;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class Storage {
    public final ConcurrentHashMap<String, ValueWithExpiry> map = new ConcurrentHashMap<>();

    public void setValue(String key, String value){
        map.put(key, new ValueWithExpiry(value));
    }
    public void setValueExpiry(String key, String value, Long expiry){
        map.put(key, new ValueWithExpiry(value, expiry));
    }
    public String getValue(String key){
        ValueWithExpiry valueObject =  map.get(key);

        if(valueObject != null && !valueObject.isExpired()){
            return valueObject.getValue();
        } else {
            return null;
        }
    }
    public List<String> getAllKeys(){
        List<String> keys = new ArrayList<>(map.keySet());

        keys.removeIf(key -> {
            ValueWithExpiry valueObject =  map.get(key);
            return valueObject != null && valueObject.isExpired();
        });

        return keys;
    }
}
