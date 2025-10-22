public class valueWithExpiry{
    String value;
    Long expiry;
    valueWithExpiry(String value, Long expiry){
        this.value = value;
        this.expiry = expiry;
    }
    valueWithExpiry(String value){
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