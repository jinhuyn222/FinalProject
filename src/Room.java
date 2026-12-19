import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Room {
    private final int id;
    private final String name;
    private String mode;
    private final int maxPlayers;
    private final Set<String> playerNames = new LinkedHashSet<>();
    private String hostName;
    
    private String state = "WAIT";
    private int countdownId; // 취소된 이전 카운트다운을 식별하기 위한 번호
    private SpeedGame speedGame; // 이 방에서 진행하는 문장 빨리 치기 게임 객체
    private ChainGame chainGame; // 이 방에서 진행하는 끝말잇기 게임 객체
    private final Set<String> resultPlayers = new HashSet<>(); // 아직 결과 화면을 확인 중인 참가자
    private final Map<String, Integer> gamePlayerIds = new LinkedHashMap<>(); // 게임 시작 당시 참가자 ID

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
        resultPlayers.remove(username);
        if (username.equals(hostName) && !playerNames.isEmpty()) {
            hostName = playerNames.iterator().next();
        }
        resetAfterResultsIfReady();
    }

    public synchronized String getState() {
        return state;
    }

    // 대기 중인 방의 방장만 게임 모드를 변경할 수 있다.
    public synchronized boolean changeMode(String username) {
        if (!"WAIT".equals(state) || !isHost(username)) {
            return false;
        }
        mode = "CHAIN".equals(mode) ? "SPEED" : "CHAIN";
        return true;
    }

    // 입장 검사와 같은 방 상태를 사용하여 시작 이후의 신규 입장을 막는다.
    public synchronized boolean startGame(String username) {
        if (!"WAIT".equals(state) || !isHost(username) || playerNames.size() < 2) {
            return false;
        }
        state = "COUNTDOWN";
        countdownId++;
        return true;
    }

    public synchronized int getCountdownId() {
        return countdownId;
    }

    // 카운트다운을 마친 뒤에도 두 명 이상이 남아 있을 때만 실제 게임을 시작한다.
    public synchronized boolean beginGame(int id) {
        if (!"COUNTDOWN".equals(state) || countdownId != id || playerNames.size() < 2) return false;
        state = "PLAYING";
        return true;
    }

    public synchronized boolean cancelCountdownIfNeeded() {
        if (!"COUNTDOWN".equals(state) || playerNames.size() >= 2) return false;
        state = "WAIT";
        return true;
    }

    public synchronized void setSpeedGame(SpeedGame game) {
        speedGame = game;
    }

    public synchronized SpeedGame getSpeedGame() {
        return speedGame;
    }

    public synchronized void setChainGame(ChainGame game) {
        chainGame = game;
    }

    public synchronized ChainGame getChainGame() {
        return chainGame;
    }

    // 현재 접속 중인 참가자 모두가 결과 확인을 완료할 때까지 방을 결과 상태로 유지한다.
    public synchronized void finishGame() {
        state = "RESULT";
        resultPlayers.clear();
        resultPlayers.addAll(playerNames);
    }

    public synchronized void setGamePlayerIds(Map<String, Integer> ids) {
        gamePlayerIds.clear();
        gamePlayerIds.putAll(ids);
    }

    public synchronized Map<String, Integer> getGamePlayerIds() {
        return new LinkedHashMap<>(gamePlayerIds);
    }

    public synchronized boolean returnToWait(String username) {
        if (!"RESULT".equals(state) || !resultPlayers.remove(username)) return false;
        resetAfterResultsIfReady();
        return true;
    }

    // 마지막 결과 확인자가 복귀하거나 퇴장하면 방은 유지하고 게임 객체만 제거한다.
    private void resetAfterResultsIfReady() {
        if ("RESULT".equals(state) && resultPlayers.isEmpty()) {
            state = "WAIT";
            speedGame = null;
            chainGame = null;
            gamePlayerIds.clear();
        }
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
