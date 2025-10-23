package storage;

public class ValueWithExpiry {
    String value;
    Long expiry;
    ValueWithExpiry(String value, Long expiry){
        this.value = value;
        this.expiry = expiry;
    }
    ValueWithExpiry(String value){
        this.value = value;
    }

    public void setValue(String value, Long expiry) {
        this.value = value;
        this.expiry = expiry;
    }
    public String getValue(){
        return this.value;
    }
    public Boolean isExpired(){
        return expiry != null && System.currentTimeMillis() > this.expiry;
    }
}