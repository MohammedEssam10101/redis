package enums;

public enum RespType{
    SIMPLE_STRING,
    BULK_STRING,
    ERROR,
    INTEGER;

    public String getPrefix(){
        switch (this) {
            case SIMPLE_STRING: return "+";
            case BULK_STRING: return "$";
            case ERROR: return "-";
            case INTEGER: return ":";
            default: return "";
        }
    }
}
