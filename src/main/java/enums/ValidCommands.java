package enums;

import utils.SubscriptionInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public enum ValidCommands {
    PING,
    ECHO,
    SET,
    GET,
    CONFIG,
    KEYS,
    INFO,
    REPLCONF,
    PSYNC,
    WAIT,
    SUBSCRIBE,
    UNSUBSCRIBE,
    PSUBSCRIBE,
    PUNSUBSCRIBE,
    QUIT,
    PUBLISH;



    public static Boolean allowedInSubscribeMode(ValidCommands receivedCommand, Set<ValidCommands> allowedCommands){
        return allowedCommands.contains(receivedCommand);
    }
}
