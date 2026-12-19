import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class SpeedGame {
    public static final int TOTAL_ROUNDS = 5;
    public static final int ROUND_SECONDS = 10;
    public static final int BREAK_SECONDS = 2;

    public enum AnswerResult {
        CORRECT, WRONG, ALREADY_SUBMITTED, INVALID_ROUND, TIME_OVER, NOT_PLAYER, GAME_OVER, ROUND_OVER
    }

    private final List<String> sentences; // 게임 시작 시 섞은 제시 문장 목록
    private final Set<String> players; // 현재 게임에 남아 있는 참가자
    private final HashMap<String, Integer> scores = new HashMap<>(); // 참가자별 누적 점수
    private final HashSet<String> submittedPlayers = new HashSet<>(); // 현재 라운드의 정답 제출자

    private int round;
    private int correctCount; // 현재 라운드의 정답 제출 인원: 순위별 점수 계산에 사용
    private String currentSentence;
    private long deadline; // 서버의 단조 시간(System.nanoTime) 기준 라운드 만료 시점
    private boolean finished;
    private boolean waitingForNextRound; // 라운드 사이 2초간 중복 전환과 제출을 막는다.

    // 서버가 읽은 문장 목록을 복사하고 섞어 방마다 서로 다른 문장을 선정한다.
    public SpeedGame(String[] playerNames, List<String> sentenceList) {
        sentences = new ArrayList<>(new HashSet<>(sentenceList));
        if (sentences.size() < TOTAL_ROUNDS) {
            throw new IllegalArgumentException("제시 문장이 부족합니다.");
        }
        Collections.shuffle(sentences);
        players = new HashSet<>(List.of(playerNames));
        for (String player : players) {
            scores.put(player, 0);
        }
    }

    // UTF-8 파일을 읽고 빈 줄과 중복 문장을 제외한다.
    public static List<String> loadSentences(Path path) throws IOException {
        List<String> list = new ArrayList<>();
        Set<String> unique = new HashSet<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.strip();
                if (!line.isEmpty() && unique.add(line)) {
                    list.add(line);
                }
            }
        }
        return list;
    }

    // 첫 라운드 시작 또는 이전 라운드가 끝났을 때만 다음 라운드로 이동한다.
    public synchronized boolean nextRound() {
        if (finished || (round > 0 && !isRoundOver())) {
            return false;
        }
        if (round >= TOTAL_ROUNDS || players.size() < 2) {
            finished = true;
            return false;
        }

        round++;
        waitingForNextRound = false;
        currentSentence = sentences.get(round - 1);
        submittedPlayers.clear();
        correctCount = 0;
        deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(ROUND_SECONDS);
        return true;
    }

    // 같은 방의 동시 제출도 한 번에 하나씩 판정하여 제출 순서를 보장한다.
    public synchronized AnswerResult submitAnswer(String username, int submittedRound, String answer) {
        if (finished) return AnswerResult.GAME_OVER;
        if (!players.contains(username)) return AnswerResult.NOT_PLAYER;
        if (round == 0 || submittedRound != round) return AnswerResult.INVALID_ROUND;
        if (waitingForNextRound) return AnswerResult.ROUND_OVER;
        if (getRemainingNanos() == 0) return AnswerResult.TIME_OVER;
        if (submittedPlayers.contains(username)) return AnswerResult.ALREADY_SUBMITTED;
        if (!currentSentence.equals(answer)) return AnswerResult.WRONG;

        int points = Math.max(0, 100 - correctCount * 20);
        scores.put(username, scores.get(username) + points);
        correctCount++;
        submittedPlayers.add(username);
        return AnswerResult.CORRECT;
    }

    // 전원 정답 제출 또는 시간 초과 시 라운드가 끝난다. 미제출자는 점수를 얻지 못한다.
    public synchronized boolean isRoundOver() {
        return round > 0 && (submittedPlayers.containsAll(players) || getRemainingNanos() == 0);
    }

    // 정답 제출 또는 시간 초과로 끝난 라운드에 대해 전환 타이머를 한 번만 예약한다.
    public synchronized boolean beginRoundBreak() {
        if (finished || waitingForNextRound || round >= TOTAL_ROUNDS || !isRoundOver()) return false;
        waitingForNextRound = true;
        return true;
    }

    public synchronized boolean isWaitingForNextRound() {
        return waitingForNextRound;
    }

    public synchronized long getRemainingNanos() {
        return Math.max(0, deadline - System.nanoTime());
    }

    // 중도 퇴장자를 현재 참가자에서 제외하여 라운드가 불필요하게 기다리지 않도록 한다.
    public synchronized void removePlayer(String username) {
        players.remove(username);
        if (players.size() < 2) finished = true;
    }

    public synchronized boolean isGameOver() {
        return finished;
    }

    public synchronized int getRound() {
        return round;
    }

    public synchronized String getCurrentSentence() {
        return currentSentence;
    }

    public synchronized int getLastAward() {
        return Math.max(0, 100 - (correctCount - 1) * 20);
    }

    // 외부에서 원본 점수 자료구조를 수정하지 못하도록 복사본을 반환한다.
    public synchronized Map<String, Integer> getScores() {
        return new HashMap<>(scores);
    }

    // 누적 점수 내림차순. 동점자는 같은 순위를 부여하고 다음 순위는 인원수만큼 건너뛴다.
    public synchronized Map<String, Integer> getRanking() {
        List<String> order = new ArrayList<>(players);
        order.sort((a, b) -> {
            int cmp = Integer.compare(scores.get(b), scores.get(a));
            return cmp != 0 ? cmp : a.compareTo(b);
        });
        Map<String, Integer> ranks = new LinkedHashMap<>();
        int rank = 0;
        for (int i = 0; i < order.size(); i++) {
            if (i == 0 || !scores.get(order.get(i)).equals(scores.get(order.get(i - 1)))) rank = i + 1;
            ranks.put(order.get(i), rank);
        }
        return ranks;
    }
}
