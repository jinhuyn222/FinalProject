import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class Game extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JTextField textField = new JTextField();
    private final JLabel userName = new JLabel();
    private final JLabel promptLabel = new JLabel("제시어", SwingConstants.CENTER);
    private final JLabel turnLabel = new JLabel("게임 시작", SwingConstants.CENTER);
    private final JLabel feedbackLabel = new JLabel(" ");
    private final JTextArea chatArea = new JTextArea();
    private final JButton sendBtn = new JButton("전송");
    private final JProgressBar timerBar = new JProgressBar();
    private final JList<String> participantList = new JList<>();
    private final JLabel participantTitle = new JLabel("참가자 현황");
    private final Timer displayTimer;

    // 서버에서 전달한 참가자 및 점수·생존 정보를 화면 표시용으로 관리한다.
    private final Map<Integer, String> players = new LinkedHashMap<>();
    private final Map<Integer, Integer> scores = new HashMap<>();
    private final Set<Integer> submitted = new HashSet<>();
    private final Set<Integer> eliminated = new HashSet<>();
    private final Set<Integer> connected = new HashSet<>();
    private String mode;
    private int selfId;
    private int sequence; // 현재 라운드 또는 차례 번호
    private int currentPlayerId;
    private boolean active;
    private boolean pending; // 답안에 대한 서버 응답을 기다리는 동안 중복 전송 방지
    private boolean finished;
    private long displayDeadline;
    private String timerPhase = "PLAY"; // 시작/라운드 대기/실제 입력 시간 표시를 구분한다.

    public Game() {
        setBorder(new EmptyBorder(8, 20, 12, 20));
        setPreferredSize(new Dimension(580, 430));
        setLayout(new BorderLayout(8, 8));

        JPanel headerPanel = new JPanel(new BorderLayout(0, 4));
        headerPanel.setPreferredSize(new Dimension(500, 115));
        turnLabel.setFont(new Font("맑은 고딕", Font.BOLD, 15));
        promptLabel.setFont(new Font("맑은 고딕", Font.BOLD, 20));
        headerPanel.add(turnLabel, BorderLayout.NORTH);
        headerPanel.add(promptLabel, BorderLayout.CENTER);
        timerBar.setStringPainted(true);
        timerBar.setPreferredSize(new Dimension(200, 20));
        headerPanel.add(timerBar, BorderLayout.SOUTH);
        add(headerPanel, BorderLayout.NORTH);

        JPanel playerPanel = new JPanel(new BorderLayout(0, 4));
        playerPanel.add(participantTitle, BorderLayout.NORTH);
        JScrollPane playerScroll = new JScrollPane(participantList);
        playerScroll.setPreferredSize(new Dimension(145, 180));
        playerPanel.add(playerScroll, BorderLayout.CENTER);
        add(playerPanel, BorderLayout.WEST);

        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        add(new JScrollPane(chatArea), BorderLayout.CENTER);

        JPanel inputPanel = new JPanel(new BorderLayout(8, 4));
        feedbackLabel.setForeground(new Color(160, 50, 45));
        inputPanel.add(feedbackLabel, BorderLayout.NORTH);
        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.add(userName, BorderLayout.WEST);
        inputRow.add(textField, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);
        inputPanel.add(inputRow, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);

        sendBtn.addActionListener(e -> submit());
        textField.addActionListener(e -> submit());

        // Swing Timer는 표시용이다. 실제 정답과 시간 초과 판정은 서버가 담당한다.
        displayTimer = new Timer(100, e -> updateTimeBar());
        updateInput();
    }

    public void showStart(String mode, String username, Map<Integer, String> roomPlayers) {
        displayTimer.stop();
        this.mode = mode;
        players.clear();
        scores.clear();
        submitted.clear();
        eliminated.clear();
        connected.clear();
        updateParticipants(roomPlayers);
        selfId = players.entrySet().stream().filter(p -> p.getValue().equals(username))
                .mapToInt(Map.Entry::getKey).findFirst().orElse(0);
        userName.setText(username);
        sequence = 0;
        currentPlayerId = 0;
        active = false;
        pending = false;
        finished = false;
        timerPhase = "PLAY";
        participantTitle.setText("SPEED".equals(mode) ? "참가자 · 점수" : "참가자 · 생존 상태");
        promptLabel.setText("CHAIN".equals(mode) ? "끝말잇기" : "문장 빨리 치기");
        turnLabel.setText("게임 시작");
        chatArea.setText("");
        textField.setText("");
        feedbackLabel.setText(" ");
        timerBar.setValue(0);
        timerBar.setString("대기");
        updateInput();
        refreshPlayers();
    }

    public void showCountdown(int seconds) {
        active = false;
        pending = false;
        timerPhase = "COUNTDOWN";
        turnLabel.setText("SPEED".equals(mode) ? "문장 빨리 치기 · 시작 준비" : "끝말잇기 · 시작 준비");
        promptLabel.setFont(new Font("맑은 고딕", Font.BOLD, 32));
        feedbackLabel.setText("잠시 후 게임이 시작됩니다.");
        beginTimer(seconds);
        updateInput();
    }

    public void showRoundBreak(int round, int seconds) {
        if (finished || !"SPEED".equals(mode) || sequence != round) return;
        active = false;
        pending = false;
        timerPhase = "BREAK";
        turnLabel.setText("문장 빨리 치기 · 라운드 " + round + " 종료");
        promptLabel.setFont(new Font("맑은 고딕", Font.BOLD, 24));
        feedbackLabel.setText("다음 라운드를 준비하세요.");
        appendHistory("[라운드 " + round + " 종료] 다음 라운드 준비 중");
        beginTimer(seconds);
        updateInput();
    }

    public void updateParticipants(Map<Integer, String> roomPlayers) {
        players.putAll(roomPlayers); // 퇴장한 참가자의 이름도 진행 내역 표시를 위해 유지한다.
        connected.clear();
        connected.addAll(roomPlayers.keySet());
        refreshPlayers();
    }

    public void startSpeedRound(int round, int seconds, String sentence) {
        if (finished || !"SPEED".equals(mode)) return;
        sequence = round;
        submitted.clear();
        pending = false;
        active = true;
        timerPhase = "PLAY";
        turnLabel.setText("문장 빨리 치기 · 라운드 " + round + " / 5");
        promptLabel.setFont(new Font("맑은 고딕", Font.BOLD, 20));
        promptLabel.setText("<html><div style='width:440px;text-align:center'>" + escape(sentence) + "</div></html>");
        textField.setText("");
        feedbackLabel.setText("제시 문장을 정확하게 입력하세요.");
        appendHistory("[라운드 " + round + "] 새 문장이 제시되었습니다.");
        beginTimer(seconds);
        refreshPlayers();
        updateInput();
    }

    public void startChainTurn(int turn, int playerId, int seconds, String word) {
        if (finished || !"CHAIN".equals(mode)) return;
        sequence = turn;
        currentPlayerId = playerId;
        pending = false;
        active = playerId == selfId && !eliminated.contains(selfId);
        timerPhase = "PLAY";
        turnLabel.setText("끝말잇기 · 현재 차례 : " + nameOf(playerId));
        promptLabel.setFont(new Font("맑은 고딕", Font.BOLD, 28));
        String head = word.substring(0, word.length() - 1);
        String last = word.substring(word.length() - 1);
        promptLabel.setText("<html>" + escape(head) + "<font color='#286AC4'>" + escape(last) + "</font></html>");
        textField.setText("");
        feedbackLabel.setText(eliminated.contains(selfId) ? "관전 중" : active ? "마지막 글자로 시작하는 단어를 입력하세요." : "상대의 차례입니다.");
        appendHistory("[차례 " + turn + "] " + nameOf(playerId) + " : " + word);
        beginTimer(seconds);
        refreshPlayers();
        updateInput();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // 서버가 보낸 제한 시간을 로컬 단조 시간으로 표시한다.
    private void beginTimer(int seconds) {
        timerBar.setMaximum(seconds * 1000);
        displayDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        displayTimer.start();
        updateTimeBar();
    }

    private void updateTimeBar() {
        long remaining = Math.max(0, displayDeadline - System.nanoTime());
        timerBar.setValue((int) TimeUnit.NANOSECONDS.toMillis(remaining));
        long seconds = (long) Math.ceil(remaining / 1_000_000_000.0);
        timerBar.setString(seconds + "초");
        if ("COUNTDOWN".equals(timerPhase)) {
            promptLabel.setText(seconds > 0 ? Long.toString(seconds) : "시작!");
        } else if ("BREAK".equals(timerPhase)) {
            promptLabel.setText(seconds > 0 ? "다음 문장까지 " + seconds + "초" : "다음 라운드 시작");
        }
        if (remaining == 0) {
            displayTimer.stop();
            active = false;
            pending = false;
            if ("PLAY".equals(timerPhase) && !finished && !submitted.contains(selfId) && !eliminated.contains(selfId)) {
                feedbackLabel.setText("시간이 종료되었습니다. 다음 진행을 기다려 주세요.");
            }
            updateInput();
        }
    }

    private void submit() {
        if (!active || pending || finished || !sendBtn.isEnabled()) return;
        String answer = textField.getText(); // 문장 모드는 앞뒤 공백까지 서버에서 확인한다.
        textField.setText(""); // 정답 여부와 관계없이 제출할 때마다 입력창을 비운다.
        if (answer.isBlank()) {
            feedbackLabel.setText("답안을 입력하세요.");
            return;
        }
        if (SwingUtilities.getWindowAncestor(this) instanceof ClientFrame frame) {
            pending = true;
            updateInput();
            if (!frame.sendGameAnswer(mode, sequence, answer)) {
                pending = false;
                feedbackLabel.setText("답안을 전송하지 못했습니다.");
                updateInput();
            } else {
                feedbackLabel.setText("서버 판정 중...");
            }
        }
    }

    private void updateInput() {
        boolean enabled = active && !pending && !finished;
        boolean wasEnabled = textField.isEnabled();
        textField.setEnabled(enabled);
        sendBtn.setEnabled(enabled);
        if (enabled && !wasEnabled) textField.requestFocusInWindow();
    }

    public void speedCorrect(int round, int playerId, int points, int total) {
        if (finished || round != sequence || !"SPEED".equals(mode)) return;
        submitted.add(playerId);
        scores.put(playerId, total);
        appendHistory(nameOf(playerId) + "님 정답! (+" + points + "점)");
        if (playerId == selfId) {
            pending = false;
            active = false;
            textField.setText("");
            feedbackLabel.setText("정답입니다! 다음 라운드를 기다려 주세요.");
        }
        refreshPlayers();
        updateInput();
    }

    public void chainCorrect(int turn, int playerId, String word) {
        if (finished || turn != sequence || !"CHAIN".equals(mode)) return;
        appendHistory(nameOf(playerId) + "님 정답: " + word);
        active = false;
        pending = false;
        displayTimer.stop();
        if (playerId == selfId) {
            textField.setText("");
            feedbackLabel.setText("정답입니다!");
        }
        updateInput();
    }

    public void rejectAnswer(int number, String reason) {
        if (finished || (number != sequence && number != 0)) return;
        pending = false;
        String message = switch (reason) {
            case "WRONG" -> "제시 문장과 일치하지 않습니다.";
            case "TOO_SHORT" -> "두 글자 이상 입력하세요.";
            case "NOT_IN_DICTIONARY" -> "사전에 없는 단어입니다.";
            case "WRONG_CONNECTION" -> "앞 단어의 마지막 글자와 연결되지 않습니다.";
            case "ALREADY_USED" -> "이미 사용한 단어입니다.";
            case "ALREADY_SUBMITTED" -> "이미 정답을 제출했습니다.";
            case "WRONG_TURN" -> "자신의 차례가 아닙니다.";
            case "TIME_OVER" -> "시간이 초과되었습니다.";
            case "ELIMINATED" -> "탈락하여 관전 중입니다.";
            case "GAME_OVER" -> "게임이 종료되었습니다.";
            case "ROUND_OVER" -> "라운드가 종료되었습니다. 다음 라운드를 기다려 주세요.";
            case "INVALID_TURN", "INVALID_ROUND" -> "진행 번호가 변경되었습니다.";
            default -> "입력 내용을 확인하세요.";
        };
        switch (reason) {
            case "ALREADY_SUBMITTED", "WRONG_TURN", "TIME_OVER", "ELIMINATED",
                    "GAME_OVER", "INVALID_TURN", "INVALID_ROUND", "ROUND_OVER" -> active = false;
            default -> { }
        }
        feedbackLabel.setText(message);
        updateInput();
    }

    public void chainEliminated(int playerId, String reason) {
        if (!"CHAIN".equals(mode)) return;
        eliminated.add(playerId);
        appendHistory(nameOf(playerId) + "님 탈락 (" + ("LEAVE".equals(reason) ? "퇴장" : "시간 초과") + ")");
        if (playerId == currentPlayerId) {
            active = false;
            pending = false;
            displayTimer.stop();
        }
        if (playerId == selfId) {
            active = false;
            pending = false;
            feedbackLabel.setText("탈락했습니다. 관전 중입니다.");
        }
        refreshPlayers();
        updateInput();
    }

    public String nameOf(int id) {
        return players.getOrDefault(id, String.valueOf(id));
    }

    private void refreshPlayers() {
        participantList.setListData(players.entrySet().stream().map(p -> {
            int id = p.getKey();
            String status;
            if (!connected.contains(id)) status = "퇴장";
            else if ("SPEED".equals(mode)) status = scores.getOrDefault(id, 0) + "점" + (submitted.contains(id) ? " ✓" : "");
            else status = eliminated.contains(id) ? "탈락" : id == currentPlayerId ? "진행 중" : "생존";
            return p.getValue() + " | " + status;
        }).toArray(String[]::new));
    }

    public void appendHistory(String line) {
        chatArea.append(line + "\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    // 결과창을 열기 전에 타이머와 입력을 종료하고 최종 내역을 화면에 남긴다.
    public void finishGame(Map<Integer, Integer> result, boolean speed) {
        displayTimer.stop();
        finished = true;
        active = false;
        pending = false;
        timerBar.setValue(0);
        timerBar.setString("종료");
        turnLabel.setText("게임 종료");
        feedbackLabel.setText("게임이 종료되었습니다.");
        appendHistory("[최종 결과]");
        for (Map.Entry<Integer, Integer> entry : result.entrySet()) {
            appendHistory(nameOf(entry.getKey()) + (speed ? " : " + entry.getValue() + "점" : " : " + entry.getValue() + "위"));
        }
        if (speed) scores.putAll(result);
        refreshPlayers();
        updateInput();
    }

    public void stopGame(String reason) {
        displayTimer.stop();
        active = false;
        pending = false;
        finished = true;
        updateInput();
        feedbackLabel.setText(reason);
    }
}
