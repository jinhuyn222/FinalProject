import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

public class ChainGame {
    public static final int TURN_SECONDS = 10;

    public enum WordResult {
        CORRECT, WRONG_TURN, INVALID_TURN, TIME_OVER, TOO_SHORT, NOT_IN_DICTIONARY,
        ALREADY_USED, WRONG_CONNECTION, ELIMINATED, GAME_OVER
    }

    // 단어 존재 여부와 사용 여부를 하나의 자료구조로 관리한다.
    // false: 미사용, true: 사용 완료. 방마다 원본 사전을 복사하여 독립적으로 사용한다.
    private final HashMap<String, Boolean> dictionary;
    private final ArrayList<String> players; // 입장 순서대로 유지하는 생존 참가자
    private final ArrayList<String> eliminatedPlayers = new ArrayList<>(); // 탈락 순서
    private final Random random = new Random();

    private int turnIndex; // 생존 참가자 목록에서 현재 차례의 인덱스
    private int turnNumber; // 이전 차례의 늦은 입력이나 타이머를 구분하는 번호
    private String currentWord;
    private long deadline; // 서버 기준 현재 차례의 만료 시점
    private boolean finished;

    public ChainGame(String[] playerNames, Map<String, Boolean> originalDictionary) {
        dictionary = new HashMap<>(originalDictionary);
        players = new ArrayList<>(List.of(playerNames));
        if (players.size() < 2 || dictionary.size() < 2) {
            throw new IllegalArgumentException("참가자 또는 단어 데이터가 부족합니다.");
        }
    }

    // UTF-8 파일에서 두 글자 이상의 한글 단어만 읽고 미사용 상태로 등록한다.
    public static HashMap<String, Boolean> loadWords(Path path) throws IOException {
        HashMap<String, Boolean> words = new HashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.strip();
                if (word.matches("[가-힣]{2,}")) {
                    words.put(word, false);
                }
            }
        }
        return words;
    }

    public synchronized void startGame() {
        if (turnNumber != 0 || finished) return;
        selectNewWord();
        beginTurn();
    }

    // 첫 제시어와 탈락 직후의 제시어는 미사용 단어 중 무작위 선정한다.
    // 가능한 경우 다음에 이을 단어가 있는 제시어를 우선한다.
    private void selectNewWord() {
        ArrayList<String> unused = new ArrayList<>();
        HashMap<Character, Integer> firstChars = new HashMap<>();
        for (Map.Entry<String, Boolean> entry : dictionary.entrySet()) {
            if (!entry.getValue()) {
                String word = entry.getKey();
                unused.add(word);
                char first = word.charAt(0);
                firstChars.put(first, firstChars.getOrDefault(first, 0) + 1);
            }
        }
        if (unused.isEmpty()) return; // 모든 단어를 소진했다면 기존 제시어를 유지한다.

        ArrayList<String> candidates = new ArrayList<>();
        for (String word : unused) {
            char first = word.charAt(0);
            char last = word.charAt(word.length() - 1);
            int successors = firstChars.getOrDefault(last, 0);
            if (first == last) successors--; // 제시어 자신은 이미 사용 처리될 단어다.
            if (successors > 0) candidates.add(word);
        }
        List<String> choices = candidates.isEmpty() ? unused : candidates;
        currentWord = choices.get(random.nextInt(choices.size()));
        dictionary.put(currentWord, true);
    }

    // 새 차례를 시작할 때 제한 시간과 차례 번호를 함께 갱신한다.
    private void beginTurn() {
        turnNumber++;
        deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TURN_SECONDS);
    }

    // 판정과 차례 갱신을 하나의 동기화된 메서드에서 처리한다.
    public synchronized WordResult submitWord(String username, int submittedTurn, String word) {
        if (finished) return WordResult.GAME_OVER;
        if (!players.contains(username)) return WordResult.ELIMINATED;
        if (turnNumber == 0 || submittedTurn != turnNumber) return WordResult.INVALID_TURN;
        if (!username.equals(getCurrentPlayer())) return WordResult.WRONG_TURN;
        if (getRemainingNanos() == 0) return WordResult.TIME_OVER;
        if (word == null || word.length() < 2) return WordResult.TOO_SHORT;
        if (!dictionary.containsKey(word)) return WordResult.NOT_IN_DICTIONARY;
        if (dictionary.get(word)) return WordResult.ALREADY_USED;
        if (word.charAt(0) != currentWord.charAt(currentWord.length() - 1)) {
            return WordResult.WRONG_CONNECTION;
        }

        dictionary.put(word, true);
        currentWord = word;
        turnIndex = (turnIndex + 1) % players.size();
        beginTurn();
        return WordResult.CORRECT;
    }

    public synchronized String eliminateOnTimeout() {
        if (finished || turnNumber == 0 || getRemainingNanos() > 0) return null;
        String player = getCurrentPlayer();
        eliminatePlayer(player);
        return player;
    }

    // 시간 초과 또는 중도 퇴장 시 생존 목록에서 제외한다.
    // 현재 차례의 참가자가 탈락한 경우에만 새 제시어와 다음 차례를 시작한다.
    public synchronized boolean eliminatePlayer(String username) {
        if (finished) return false;
        int index = players.indexOf(username);
        if (index < 0) return false;
        boolean current = index == turnIndex;
        players.remove(index);
        eliminatedPlayers.add(username);

        if (players.size() <= 1) {
            finished = true;
            return true;
        }
        if (index < turnIndex) turnIndex--;
        if (turnIndex >= players.size()) turnIndex = 0;
        if (current) {
            selectNewWord();
            beginTurn();
        }
        return true;
    }

    public synchronized int getTurnNumber() { return turnNumber; }
    public synchronized String getCurrentWord() { return currentWord; }
    public synchronized String getCurrentPlayer() { return finished ? null : players.get(turnIndex); }
    public synchronized long getRemainingNanos() { return Math.max(0, deadline - System.nanoTime()); }
    public synchronized boolean isGameOver() { return finished; }

    // 마지막 생존자가 1위, 이후 탈락 순서의 역순으로 순위를 반환한다.
    public synchronized List<String> getRanking() {
        if (!finished) return List.of();
        List<String> ranking = new ArrayList<>(players);
        List<String> eliminated = new ArrayList<>(eliminatedPlayers);
        Collections.reverse(eliminated);
        ranking.addAll(eliminated);
        return ranking;
    }
}
