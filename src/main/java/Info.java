public class Info {
    private String role;

    Info(String role){
        this.role = role;
    }

    String replicationInfo(){
        String info = "";
        info += "#replication\n"; // replication header
        // role
        info += "role:" + this.role;

        return info;
    }
}
