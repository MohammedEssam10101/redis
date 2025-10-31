package utils;

import java.io.BufferedWriter;
import java.util.*;

public class Info {
    private String role;
    private String masterReplId = "8371b4fb1155b71f4a04d3e1bc3e18c4a990aeeb";
    private String masterReplOffset = "0";
    private int masterPort;
    private int numberOfConnectedReplicas = 0;
    private int numberOfACKsReceived = 0;
    private List<BufferedWriter> connectedReplicas = new ArrayList<>();
    public static Channels channels = new Channels();


    //Constructor
    public Info(String role){
        this.role = role;
    }

    // Getters
    public String getReplId(){
        return masterReplId;
    }
    public String getReplOffset(){
        return masterReplOffset;
    }
    public int getNumberOfConnectedReplicas() {
        return numberOfConnectedReplicas;
    }
    public List<BufferedWriter> getConnectedReplicas() {
        return connectedReplicas;
    }
    public int getMasterPort() {
        return masterPort;
    }
    public int getNumberOfACKsReceived() {
        return numberOfACKsReceived;
    }


    // Setters
    public void setMasterPort(int masterPort) {
        this.masterPort = masterPort;
    }
    public void setNumberOfACKsReceived(int numberOfACKsReceived) {
        this.numberOfACKsReceived = numberOfACKsReceived;
    }


    public Boolean noConnectedReplicas(){
        return this.connectedReplicas.isEmpty();
    }
    public Boolean isMaster(){
        return role.equals("master");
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
    public void incrementReplOffset(long number){
        this.masterReplOffset = String.valueOf(Long.parseLong(this.masterReplOffset) + number);
    }
    public void incrementACKsReceived(){
        this.numberOfACKsReceived++;
    }
    public void addConnectedReplica(BufferedWriter output){
        this.connectedReplicas.add(output);
        this.numberOfConnectedReplicas++;
    }

}
