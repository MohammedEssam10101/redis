import java.io.BufferedWriter;
import java.util.ArrayList;
import java.util.List;

public class Info {
    private String role;
    private String masterReplId = "8371b4fb1155b71f4a04d3e1bc3e18c4a990aeeb";
    private String masterReplOffset = "0";
    private int masterPort;
    public List<BufferedWriter> replicasBufferedWriter = new ArrayList<>();

    Info(String role){
        this.role = role;
    }

    String replicationInfo(){
        String info = "";
        info += "#replication\n"; // replication header
        // role
        info += "role:" + this.role + "\n";
        // replication id
        info += "master_replid:" + masterReplId + "\n";
        // replication offset
        info += "master_repl_offset:" + masterReplOffset;

        return info;
    }

    String getReplId(){
        return masterReplId;
    }
    String getReplOffset(){
        return masterReplOffset;
    }

    Boolean isMaster(){
        return role.equals("master");
    }

    public int getMasterPort() {
        return masterPort;
    }

    public void setMasterPort(int masterPort) {
        this.masterPort = masterPort;
    }

    public void incrementReplOffset(long number){
        System.out.println("Before: "+ this.masterReplOffset);
        System.out.println("num to increment: "+number);
        this.masterReplOffset += number;
        System.out.println("After: "+this.masterReplOffset);
    }

}
