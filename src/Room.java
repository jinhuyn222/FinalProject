import java.util.LinkedHashSet;
import java.util.Set;

public class Room {
    private final int id;
    private final String name;
    private String mode;
    private final int maxPlayers;
    private final Set<String> playerNames = new LinkedHashSet<>();
    private String hostName;
    
    private String state = "WAIT";

    public Room(int id, String name, String mode, int maxPlayers, String hostName) {
        if (maxPlayers < 2) {
            throw new IllegalArgumentException("최대 인원은 2명 이상이어야 합니다.");
        }

        this.id = id;
        this.name = name;
        this.mode = mode;
        this.maxPlayers = maxPlayers;
        this.hostName = hostName;
        playerNames.add(hostName);
    }

    public int getId() {
        return id;
    }

    public synchronized boolean tryJoin(String username) {
        if (!"WAIT".equals(state) || playerNames.size() >= maxPlayers) {
            return false;
        }

        return playerNames.add(username);
    }

    public synchronized void leave(String username) {
        playerNames.remove(username);
        if (username.equals(hostName) && !playerNames.isEmpty()) {
            hostName = playerNames.iterator().next();
        }
    }

    public synchronized String getState() {
        return state;
    }

    public synchronized String toRoomInfoMessage() {
        return "/ROOM_INFO " + id + " " + mode + " "
                + playerNames.size() + " " + maxPlayers + " "
                + state + " " + name;
    }
    
    public synchronized boolean isHost(String username) {
        return hostName.equals(username);
    }
    
    public String getName() {
        return name;
    }

    public synchronized String getMode() {
        return mode;
    }

    public synchronized String getHostName() {
        return hostName;
    }

    public synchronized String[] getPlayerNames() {
        return playerNames.toArray(new String[0]);
    }
}
