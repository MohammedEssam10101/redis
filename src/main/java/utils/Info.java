package utils;

import java.io.BufferedWriter;
import java.util.ArrayList;
import java.util.List;

public class Info {
    private String role;
    private String masterReplId = "8371b4fb1155b71f4a04d3e1bc3e18c4a990aeeb";
    private String masterReplOffset = "0";
    private int masterPort;
    public List<BufferedWriter> replicasBufferedWriter = new ArrayList<>();

    public Info(String role){
        this.role = role;
    }

    public String replicationInfo(){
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

    public String getReplId(){
        return masterReplId;
    }
    public String getReplOffset(){
        return masterReplOffset;
    }

    public Boolean isMaster(){
        return role.equals("master");
    }

    public int getMasterPort() {
        return masterPort;
    }

    public void setMasterPort(int masterPort) {
        this.masterPort = masterPort;
    }

    public void incrementReplOffset(long number){
        this.masterReplOffset = String.valueOf(Long.parseLong(this.masterReplOffset) + number);
    }

}
