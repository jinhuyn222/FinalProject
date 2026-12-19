import java.awt.EventQueue;
import java.io.*;
import java.net.Socket;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Dimension;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class ClientFrame extends JFrame {

	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	private Socket socket;
	private DataInputStream dis;
	private DataOutputStream dos;
	
	private Lobby lobby = new Lobby();
	private Wait wait = new Wait();
	private Game game = new Game();
	
	private int currentRoomId;
	private String currentRoomName;
	private boolean leavingRoom;
	private boolean returningWait;
	private String currentRoomState = "WAIT";
	private Result resultDialog;
	private final Map<Integer, String> roomPlayers = new LinkedHashMap<>();
	private String username;

	/**
	 * Launch the application.
	 */
	public static void main(String[] args) {
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					ClientFrame frame = new ClientFrame();
					frame.setVisible(true);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		});
	}

	/**
	 * Create the frame.
	 */
	public ClientFrame() {
		//첫화면 세팅
		contentPane = lobby;
		contentPane.setVisible(true);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		// 로비, 대기실, 게임 화면에서 같은 창 크기와 최소 크기를 사용한다.
		setBounds(100, 100, 820, 580);
		setMinimumSize(new Dimension(720, 520));
		contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
		setContentPane(contentPane);

	}
	
	public ClientFrame(Socket socket, DataInputStream dis, DataOutputStream dos, String username) {
		this();
		this.socket = socket;
		this.dis = dis;
		this.dos = dos;
		this.username = username;
		setTitle(username);
		wait.setUserName(username);
		requestRoomList();
		
	}
	
	public void createRoom(String roomName, CreateRoom dialog) {
		try {
			dos.writeUTF("/CREATE_ROOM " + roomName);
			dos.flush();

			String response = dis.readUTF();
			if (response.startsWith("/ROOM_CREATE_OK ")) {
				int roomId = Integer.parseInt(response.split(" ", 2)[1]);
				dialog.dispose();
				showWaitRoom(roomId, roomName, username, "CHAIN", new String[] {username});
			} else {
				JOptionPane.showMessageDialog(dialog, "방을 만들 수 없습니다. 방 이름을 확인하세요.");
			}
		} catch (IOException e) {
			JOptionPane.showMessageDialog(dialog, "서버와 통신하는 중 오류가 발생했습니다.");
		}
	}

	private void showWaitRoom(int roomId, String roomName, String hostName,
			String gameMode, String[] playerNames) {
		currentRoomId = roomId;
		currentRoomName = roomName;
		leavingRoom = false;
		returningWait = false;
		currentRoomState = "WAIT";
		roomPlayers.clear();
		wait.clearChat();
		wait.setRoomInfo(roomName, hostName, gameMode);
		wait.setParticipants(playerNames);
		wait.setHostControls(username.equals(hostName));

		contentPane = wait;
		setContentPane(contentPane);
		revalidate();
		repaint();
		startWaitReceiver();
	}

	public void requestRoomList() {
	    try {
	        dos.writeUTF("/ROOM_LIST");
	        dos.flush();

	        String response;
	        do {
	            response = dis.readUTF();
	        } while (!response.startsWith("/ROOM_LIST_OK "));

	        int roomCount = Integer.parseInt(response.split(" ", 2)[1]);
	        String[] roomRows = new String[roomCount];
	        int[] roomIds = new int[roomCount];

	        for (int i = 0; i < roomCount; i++) {
	            String[] roomInfo = dis.readUTF().split(" ", 7);

	            int roomId = Integer.parseInt(roomInfo[1]);
	            String mode = roomInfo[2];
	            String currentPlayers = roomInfo[3];
	            String maxPlayers = roomInfo[4];
	            String state = roomInfo[5];
	            String roomName = roomInfo[6];

	            roomIds[i] = roomId;
	            roomRows[i] = "[" + roomId + "] " + roomName
	                    + "  |  " + ("CHAIN".equals(mode) ? "끝말잇기" : "문장 빨리 치기")
	                    + "  |  " + currentPlayers + "/" + maxPlayers
	                    + "  |  " + ("WAIT".equals(state) ? "대기 중" : "게임 중");
	        }

	        lobby.setRoomList(roomRows, roomIds);
	    } catch (IOException e) {
	        JOptionPane.showMessageDialog(this, "서버에서 방 목록을 불러오지 못했습니다.");
	    }
	}
	
	public void joinRoom(int roomId) {
	    try {
	        dos.writeUTF("/JOIN_ROOM " + roomId);
	        dos.flush();

	        String response;
	        do {
	            response = dis.readUTF();
	        } while (!response.startsWith("/ROOM_JOIN_OK ")
	                && !response.equals("/ROOM_JOIN_FAIL"));

	        if (response.equals("/ROOM_JOIN_FAIL")) {
	            JOptionPane.showMessageDialog(this, "방에 참가할 수 없습니다.");
	            return;
	        }

	        String[] args = response.split(" ", 4);
	        int joinedRoomId = Integer.parseInt(args[1]);
	        String gameMode = args[2];
	        int playerCount = Integer.parseInt(args[3]);

	        String roomName = dis.readUTF();
	        String hostName = dis.readUTF();
	        String[] playerNames = new String[playerCount];

	        for (int i = 0; i < playerCount; i++) {
	            playerNames[i] = dis.readUTF();
	        }

	        showWaitRoom(joinedRoomId, roomName, hostName, gameMode, playerNames);
	    } catch (IOException e) {
	        JOptionPane.showMessageDialog(this, "서버와 통신하는 중 오류가 발생했습니다.");
	    }
	}

	public boolean sendRoomChat(String input) {
		String body = input.trim();
		return currentRoomId != 0 && !leavingRoom && !body.isEmpty()
				&& sendWaitCommand("/CHAT " + body);
	}

	public void requestLeaveRoom() {
		if (currentRoomId != 0 && !leavingRoom && !returningWait) {
			leavingRoom = sendWaitCommand("/LEAVE_ROOM");
			if (leavingRoom && resultDialog != null) resultDialog.setPending(true);
		}
	}

	// 방을 유지한 채 결과 확인을 끝냈다고 서버에 알린다.
	public void requestReturnWait() {
		if (currentRoomId == 0 || leavingRoom || returningWait || resultDialog == null) return;
		returningWait = sendWaitCommand("/RETURN_WAIT");
		if (returningWait) resultDialog.setPending(true);
	}

	private void closeResult() {
		if (resultDialog != null) {
			resultDialog.dispose();
			resultDialog = null;
		}
	}

	private void showWaitAfterResult() {
		closeResult();
		returningWait = false;
		game.stopGame("대기실로 돌아왔습니다.");
		wait.setHostControls(false);
		wait.appendChat("[공지] 대기실로 돌아왔습니다. 다른 참가자의 결과 확인을 기다립니다.");
		contentPane = wait;
		setContentPane(contentPane);
		revalidate();
		repaint();
	}

	public void requestChangeMode() {
		if (currentRoomId != 0 && !leavingRoom && contentPane == wait) {
			sendWaitCommand("/CHANGE_MODE");
		}
	}

	public void requestStartGame() {
		if (currentRoomId != 0 && !leavingRoom && contentPane == wait) {
			sendWaitCommand("/START_GAME");
		}
	}

	// 게임 화면에서 입력한 답안을 현재 라운드/차례 번호와 함께 서버에 전송한다.
	public boolean sendGameAnswer(String mode, int sequence, String answer) {
		if (currentRoomId == 0 || leavingRoom || contentPane != game || sequence <= 0) return false;
		String command = "SPEED".equals(mode) ? "/SPEED_ANSWER" : "/CHAIN_ANSWER";
		return sendWaitCommand(command + " " + sequence + " " + answer);
	}

	private boolean sendWaitCommand(String message) {
		try {
			dos.writeUTF(message);
			dos.flush();
			return true;
		} catch (IOException e) {
			JOptionPane.showMessageDialog(this, "서버에 메시지를 보내지 못했습니다.");
			return false;
		}
	}

	private void startWaitReceiver() {
		Thread receiver = new Thread(() -> {
			try {
				while (true) {
					String message = dis.readUTF();
					if (message.equals("/LEAVE_OK")) {
						SwingUtilities.invokeLater(this::showLobbyAfterLeave);
						return;
					}

					SwingUtilities.invokeLater(() -> handleWaitMessage(message));
				}
			} catch (IOException e) {
				SwingUtilities.invokeLater(() -> {
					currentRoomId = 0;
					leavingRoom = false;
					returningWait = false;
					closeResult();
					wait.setHostControls(false);
					wait.appendChat("[공지] 서버와 연결이 끊겼습니다.");
					if (contentPane == game) game.stopGame("서버와 연결이 끊겼습니다.");
				});
			}
		}, "wait-room-receiver");

		receiver.setDaemon(true);
		receiver.start();
	}

	private void showLobbyAfterLeave() {
		closeResult();
		game.stopGame("방을 나갔습니다.");
		currentRoomId = 0;
		currentRoomName = null;
		leavingRoom = false;
		returningWait = false;
		currentRoomState = "WAIT";
		roomPlayers.clear();

		contentPane = lobby;
		setContentPane(contentPane);
		revalidate();
		repaint();
		requestRoomList();
	}

	private void handleWaitMessage(String message) {
		String[] args = message.split(" ", 3);
		switch (args[0]) {
			case "/RETURN_WAIT_OK":
				showWaitAfterResult();
				break;
			case "/RETURN_WAIT_FAIL":
				returningWait = false;
				if (resultDialog != null) resultDialog.setPending(false);
				JOptionPane.showMessageDialog(this, "현재 대기실로 돌아갈 수 없습니다.");
				break;
			case "/ROOM_STATE":
				updateRoomState(message);
				break;
			case "/MODE_CHANGE_FAIL":
				JOptionPane.showMessageDialog(this, "대기 중인 방의 방장만 모드를 변경할 수 있습니다.");
				break;
			case "/GAME_START_FAIL":
				String reason = args.length > 1 ? args[1] : "";
				String error = switch (reason) {
					case "HOST" -> "방장만 게임을 시작할 수 있습니다.";
					case "MIN_PLAYERS" -> "최소 2명이 참가해야 게임을 시작할 수 있습니다.";
					case "DATA" -> "서버에 해당 모드의 게임 데이터가 부족합니다.";
					default -> "현재 게임을 시작할 수 없습니다.";
				};
				JOptionPane.showMessageDialog(this, error);
				break;
			case "/GAME_START":
				if (args.length == 3 && args[1].equals(String.valueOf(currentRoomId))) {
					showGame(args[2]);
				}
				break;
			case "/GAME_CANCEL":
				if (contentPane == game) {
					game.stopGame("참가 인원이 부족해 시작이 취소되었습니다.");
					wait.appendChat("[공지] 참가 인원이 부족해 게임 시작이 취소되었습니다.");
					contentPane = wait;
					setContentPane(contentPane);
					revalidate();
					repaint();
				}
				break;
			case "/ROOM_NOTICE":
				if (args.length == 3 && args[1].equals("JOIN")) {
					wait.appendChat("[공지] " + args[2] + "님이 입장했습니다.");
				} else if (args.length == 3 && args[1].equals("LEAVE")) {
					wait.appendChat("[공지] " + args[2] + "님이 퇴장했습니다.");
					if (contentPane == game) game.appendHistory("[공지] " + args[2] + "님이 퇴장했습니다.");
				}
				break;
			case "/CHAT_MSG":
				if (args.length == 3) {
					int senderId = Integer.parseInt(args[1]);
					String sender = roomPlayers.getOrDefault(senderId, args[1]);
					wait.appendChat(sender + ": " + args[2]);
				}
				break;
			default:
				if (contentPane == game) handleGameMessage(message);
				break;
		}
	}

	private void updateRoomState(String message) {
		String[] args = message.split(" ");
		if (args.length < 5 || !args[1].equals(String.valueOf(currentRoomId))) {
			return;
		}

		roomPlayers.clear();
		String[] names = new String[args.length - 5];
		for (int i = 5; i < args.length; i++) {
			String[] player = args[i].split(":", 2);
			roomPlayers.put(Integer.parseInt(player[0]), player[1]);
			names[i - 5] = player[1];
		}

		String hostName = roomPlayers.getOrDefault(Integer.parseInt(args[4]), "");
		wait.setRoomInfo(currentRoomName, hostName, args[2]);
		wait.setParticipants(names);
		wait.setHostControls(username.equals(hostName) && "WAIT".equals(args[3]));
		if ("RESULT".equals(currentRoomState) && "WAIT".equals(args[3])) {
			wait.appendChat("[공지] 결과 확인이 끝났습니다. 다시 게임을 시작할 수 있습니다.");
		}
		currentRoomState = args[3];
		if (contentPane == game) game.updateParticipants(roomPlayers);
	}

	private void showGame(String mode) {
		game.showStart(mode, username, roomPlayers);
		contentPane = game;
		setContentPane(contentPane);
		// 화면이 전환되어도 기존 창의 크기와 위치를 유지한다.
		revalidate();
		repaint();
	}

	// 수신 스레드에서 받은 서버 메시지를 EDT에서 게임 UI에 반영한다.
	private void handleGameMessage(String message) {
		try {
			String command = message.split(" ", 2)[0];
			switch (command) {
				case "/GAME_COUNTDOWN": {
					String[] a = message.split(" ");
					if (a.length == 2) game.showCountdown(Integer.parseInt(a[1]));
					break;
				}
				case "/SPEED_BREAK": {
					String[] a = message.split(" ");
					if (a.length == 3) game.showRoundBreak(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
					break;
				}
				case "/SPEED_ROUND": {
					String[] a = message.split(" ", 4);
					if (a.length == 4) game.startSpeedRound(Integer.parseInt(a[1]), Integer.parseInt(a[2]), a[3]);
					break;
				}
				case "/SPEED_CORRECT": {
					String[] a = message.split(" ");
					if (a.length == 5) game.speedCorrect(Integer.parseInt(a[1]), Integer.parseInt(a[2]),
							Integer.parseInt(a[3]), Integer.parseInt(a[4]));
					break;
				}
				case "/CHAIN_TURN": {
					String[] a = message.split(" ", 5);
					if (a.length == 5) game.startChainTurn(Integer.parseInt(a[1]), Integer.parseInt(a[2]),
							Integer.parseInt(a[3]), a[4]);
					break;
				}
				case "/CHAIN_WORD": {
					String[] a = message.split(" ", 4);
					if (a.length == 4) game.chainCorrect(Integer.parseInt(a[1]), Integer.parseInt(a[2]), a[3]);
					break;
				}
				case "/CHAIN_ELIMINATED": {
					String[] a = message.split(" ", 4);
					if (a.length == 4) game.chainEliminated(Integer.parseInt(a[2]), a[3]);
					break;
				}
				case "/SPEED_REJECT":
				case "/CHAIN_REJECT": {
					String[] a = message.split(" ", 3);
					if (a.length == 3) game.rejectAnswer(Integer.parseInt(a[1]), a[2]);
					break;
				}
				case "/SPEED_END":
				case "/CHAIN_END": {
					showResult(message, "/SPEED_END".equals(command));
					break;
				}
				default: break;
			}
		} catch (NumberFormatException e) {
			game.appendHistory("[공지] 잘못된 게임 메시지를 수신했습니다.");
		}
	}

	// 서버가 계산한 순위를 그대로 사용하고, 동일한 순위는 공동 순위로 표시한다.
	private void showResult(String message, boolean speed) {
		String[] entries = message.split(" ");
		Map<Integer, Integer> results = new LinkedHashMap<>();
		Map<Integer, Integer> ranks = new LinkedHashMap<>();
		Map<Integer, Integer> rankCounts = new HashMap<>();
		for (int i = 1; i < entries.length; i++) {
			String[] entry = entries[i].split(":");
			if (entry.length != (speed ? 3 : 2)) continue;
			int id = Integer.parseInt(entry[0]);
			int value = Integer.parseInt(entry[1]);
			int rank = speed ? Integer.parseInt(entry[2]) : value;
			results.put(id, value);
			ranks.put(id, rank);
			rankCounts.put(rank, rankCounts.getOrDefault(rank, 0) + 1);
		}
		game.finishGame(results, speed);
		Object[][] rows = new Object[ranks.size()][speed ? 3 : 2];
		int i = 0;
		for (Map.Entry<Integer, Integer> entry : ranks.entrySet()) {
			int id = entry.getKey();
			int rank = entry.getValue();
			String label = rank == 0 ? "기권"
					: (rankCounts.get(rank) > 1 ? "공동 " : "") + rank + "위";
			rows[i++] = speed ? new Object[] {label, game.nameOf(id), results.get(id)}
					: new Object[] {label, game.nameOf(id)};
		}
		closeResult();
		Result dialog = new Result(this, speed, rows);
		resultDialog = dialog;
		SwingUtilities.invokeLater(() -> {
			if (resultDialog == dialog && isShowing()) dialog.setVisible(true);
		});
	}
}
