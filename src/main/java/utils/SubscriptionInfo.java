package utils;

import java.util.ArrayList;
import java.util.List;

public class SubscriptionInfo {
    private Boolean subscribeMode = false;
    private List<String> subscribedChannels = new ArrayList<>();
    private int numOfSubscribedChannels = 0;

    public void setSubscribeMode(Boolean inSubscribeMode) {
        this.subscribeMode = inSubscribeMode;
    }
    public List<String> getSubscribedChannels() {
        return subscribedChannels;
    }
    public int getNumOfSubscribedChannels() {
        return numOfSubscribedChannels;
    }

    public Boolean inSubscribeMode() {
        return subscribeMode;
    }
    public void addSubscribedChannel(String channel) {
        this.subscribedChannels.add(channel);
    }
    public void incrementNumOfSubscribedChannels() {
        this.numOfSubscribedChannels++;
    }
    public void removeChannel(String channel){
        this.subscribedChannels.remove(channel);
        this.numOfSubscribedChannels--;
    }
}
