import java.awt.EventQueue;
import java.io.*;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Dimension;
import javax.swing.JLabel;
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
	private final Map<Integer, String> roomPlayers = new HashMap<>();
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
		setPreferredSize(new Dimension(600, 480));
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setBounds(100, 100, 450, 300);
		//contentPane = new JPanel();
		contentPane.setPreferredSize(new Dimension(580, 430));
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
		roomPlayers.clear();
		wait.clearChat();
		wait.setRoomInfo(roomName, hostName, gameMode);
		wait.setParticipants(playerNames);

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
	            String roomName = roomInfo[6];

	            roomIds[i] = roomId;
	            roomRows[i] = "[" + roomId + "] " + roomName
	                    + "  |  " + mode
	                    + "  |  " + currentPlayers + "/" + maxPlayers;
	        }

	        lobby.setRoomList(roomRows, roomIds);
	    } catch (IOException e) {
	        e.printStackTrace();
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
		if (currentRoomId != 0 && !leavingRoom) {
			leavingRoom = sendWaitCommand("/LEAVE_ROOM");
		}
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
					wait.appendChat("[공지] 서버와 연결이 끊겼습니다.");
				});
			}
		}, "wait-room-receiver");

		receiver.setDaemon(true);
		receiver.start();
	}

	private void showLobbyAfterLeave() {
		currentRoomId = 0;
		currentRoomName = null;
		leavingRoom = false;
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
			case "/ROOM_STATE":
				updateRoomState(message);
				break;
			case "/ROOM_NOTICE":
				if (args.length == 3 && args[1].equals("JOIN")) {
					wait.appendChat("[공지] " + args[2] + "님이 입장했습니다.");
				} else if (args.length == 3 && args[1].equals("LEAVE")) {
					wait.appendChat("[공지] " + args[2] + "님이 퇴장했습니다.");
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
	}
}
