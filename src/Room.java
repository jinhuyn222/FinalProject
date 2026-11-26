import java.util.HashSet;
import java.util.Set;

public class Room {
    private final int id;
    private final String name;
    private String mode;
    private final int maxPlayers;
    private final String password;
    private final Set<String> playerNames = new HashSet<>();
    private String hostName;
    
    private String state = "WAIT";

    public Room(int id, String name, String mode, int maxPlayers,
                String password, String hostName) {
        if (maxPlayers < 2) {
            throw new IllegalArgumentException("최대 인원은 2명 이상이어야 합니다.");
        }

        this.id = id;
        this.name = name;
        this.mode = mode;
        this.maxPlayers = maxPlayers;
        this.password = password == null ? "" : password;
        this.hostName = hostName;
        playerNames.add(hostName);
    }

    public int getId() {
        return id;
    }

    public synchronized boolean tryJoin(String username, String enteredPassword) {
        if (!"WAIT".equals(state) || playerNames.size() >= maxPlayers) {
            return false;
        }

        if (!password.isEmpty() && !password.equals(enteredPassword)) {
            return false;
        }

        return playerNames.add(username);
    }

    public synchronized void leave(String username) {
        playerNames.remove(username);
    }

    public synchronized String toRoomInfoMessage() {
        int locked = password.isEmpty() ? 0 : 1;

        return "/ROOM_INFO " + id + " " + mode + " "
                + playerNames.size() + " " + maxPlayers + " "
                + state + " " + locked + " " + name;
    }
    
    public synchronized boolean isHost(String username) {
        return hostName.equals(username);
    }
}