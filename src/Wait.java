import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.FlowLayout;
import java.awt.Dimension;
import java.awt.event.ActionListener;
import javax.swing.JTextArea;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JLabel;
import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class Wait extends JPanel {

	private static final long serialVersionUID = 1L;
	private JTextField textField;
	private JTextArea chatArea;
	private JLabel roomNameLabel;
	private JLabel hostNameLabel;
	private JLabel gameModeLabel;
	private JList<String> participantList;
	private JLabel userName;
	private JButton changeModeBtn;
	private JButton startBtn;

	public Wait() {
		setBorder(new EmptyBorder(12, 20, 12, 20));
		setPreferredSize(new Dimension(800, 540));
		setLayout(new BorderLayout(10, 10));

		// 방 정보와 조작 버튼을 별도 영역에 배치하여 서로 겹치지 않도록 한다.
		JPanel headerPanel = new JPanel(new BorderLayout(12, 6));
		add(headerPanel, BorderLayout.NORTH);

		roomNameLabel = new JLabel("roomName");
		roomNameLabel.setFont(roomNameLabel.getFont().deriveFont(java.awt.Font.BOLD, 16f));
		headerPanel.add(roomNameLabel, BorderLayout.NORTH);

		JPanel info = new JPanel(new GridLayout(0, 1, 0, 4));
		hostNameLabel = new JLabel("방장 : 이름");
		gameModeLabel = new JLabel("게임 모드");
		info.add(hostNameLabel);
		info.add(gameModeLabel);
		headerPanel.add(info, BorderLayout.CENTER);

		JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 5));
		headerPanel.add(btns, BorderLayout.EAST);

		changeModeBtn = new JButton("모드 변경");
		btns.add(changeModeBtn);
		changeModeBtn.setEnabled(false);
		changeModeBtn.addActionListener(e -> {
			if (SwingUtilities.getWindowAncestor(this) instanceof ClientFrame frame) {
				frame.requestChangeMode();
			}
		});

		startBtn = new JButton("게임 시작");
		btns.add(startBtn);
		startBtn.setEnabled(false);
		startBtn.addActionListener(e -> {
			if (SwingUtilities.getWindowAncestor(this) instanceof ClientFrame frame) {
				frame.requestStartGame();
			}
		});

		JButton exitBtn = new JButton("X");
		btns.add(exitBtn);
		exitBtn.addActionListener(e -> {
			if (SwingUtilities.getWindowAncestor(this) instanceof ClientFrame frame) {
				frame.requestLeaveRoom();
			}
		});

		// 채팅 입력창이 남은 공간을 사용하도록 하고 전송 버튼은 오른쪽에 유지한다.
		JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
		add(inputPanel, BorderLayout.SOUTH);
		userName = new JLabel("이름");
		inputPanel.add(userName, BorderLayout.WEST);
		textField = new JTextField();
		textField.setColumns(10);
		inputPanel.add(textField, BorderLayout.CENTER);
		JButton sendBtn = new JButton("전송");
		inputPanel.add(sendBtn, BorderLayout.EAST);

		ActionListener sendAction = e -> {
			if (SwingUtilities.getWindowAncestor(this) instanceof ClientFrame frame
					&& frame.sendRoomChat(textField.getText())) {
				textField.setText("");
			}
		};
		sendBtn.addActionListener(sendAction);
		textField.addActionListener(sendAction);

		participantList = new JList<>();
		JScrollPane participantScroll = new JScrollPane(participantList);
		participantScroll.setPreferredSize(new Dimension(150, 0));
		add(participantScroll, BorderLayout.WEST);

		chatArea = new JTextArea();
		chatArea.setEditable(false);
		chatArea.setLineWrap(true);
		chatArea.setWrapStyleWord(true);
		add(new JScrollPane(chatArea), BorderLayout.CENTER);
	}

	public void appendChat(String line) {
		chatArea.append(line + "\n");
		chatArea.setCaretPosition(chatArea.getDocument().getLength());
	}

	public void clearChat() {
		chatArea.setText("");
		textField.setText("");
	}

	public void setRoomInfo(String roomName, String hostName, String gameMode) {
		roomNameLabel.setText(roomName);
		hostNameLabel.setText("방장 : " + hostName);
		gameModeLabel.setText("CHAIN".equals(gameMode) ? "끝말잇기" : "문장 빨리 치기");
	}

	public void setHostControls(boolean enabled) {
		changeModeBtn.setEnabled(enabled);
		startBtn.setEnabled(enabled);
	}

	public void setParticipants(String[] playerNames) {
		participantList.setListData(playerNames);
	}

	public void setUserName(String username) {
		userName.setText(username);
	}
}