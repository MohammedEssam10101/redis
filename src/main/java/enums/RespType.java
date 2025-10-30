package enums;

public enum RespType{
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
