import javax.swing.JPanel;
import java.awt.BorderLayout;
import javax.swing.JTextArea;
import javax.swing.JList;
import java.awt.Dimension;
import javax.swing.JScrollPane;
import javax.swing.JLabel;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JTextField;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import java.awt.Component;
import java.awt.GridBagLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import javax.swing.SwingConstants;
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

	/**
	 * Create the panel.
	 */
	public Wait() {
		setBorder(new EmptyBorder(0, 30, 0, 30));
		setPreferredSize(new Dimension(580, 430));
		setLayout(new BorderLayout(0, 0));
		
		JPanel headerPanel = new JPanel();
		headerPanel.setPreferredSize(new Dimension(0, 48));
		add(headerPanel, BorderLayout.NORTH);
		headerPanel.setLayout(new BorderLayout(0, 0));
		
		JPanel info = new JPanel();
		headerPanel.add(info, BorderLayout.CENTER);
		GridBagLayout gbl_info = new GridBagLayout();
		gbl_info.columnWidths = new int[]{83, 100, 90, 0};
		gbl_info.rowHeights = new int[]{15, 0};
		gbl_info.columnWeights = new double[]{0.0, 0.0, 0.0, Double.MIN_VALUE};
		gbl_info.rowWeights = new double[]{1.0, Double.MIN_VALUE};
		info.setLayout(gbl_info);
		
		roomNameLabel = new JLabel("roomName");
		GridBagConstraints gbc_roomNameLabel = new GridBagConstraints();
		gbc_roomNameLabel.insets = new Insets(0, 0, 0, 5);
		gbc_roomNameLabel.gridx = 0;
		gbc_roomNameLabel.gridy = 0;
		info.add(roomNameLabel, gbc_roomNameLabel);
		
		hostNameLabel = new JLabel("방장 : 이름");
		hostNameLabel.setHorizontalAlignment(SwingConstants.CENTER);
		hostNameLabel.setPreferredSize(new Dimension(100, 15));
		GridBagConstraints gbc_hostNameLabel = new GridBagConstraints();
		gbc_hostNameLabel.insets = new Insets(0, 0, 0, 5);
		gbc_hostNameLabel.gridx = 1;
		gbc_hostNameLabel.gridy = 0;
		info.add(hostNameLabel, gbc_hostNameLabel);
		
		gameModeLabel = new JLabel("게임 모드");
		gameModeLabel.setHorizontalAlignment(SwingConstants.CENTER);
		gameModeLabel.setPreferredSize(new Dimension(90, 15));
		GridBagConstraints gbc_gameModeLabel = new GridBagConstraints();
		gbc_gameModeLabel.gridx = 2;
		gbc_gameModeLabel.gridy = 0;
		info.add(gameModeLabel, gbc_gameModeLabel);
		
		JPanel btns = new JPanel();
		headerPanel.add(btns, BorderLayout.EAST);
		GridBagLayout gbl_btns = new GridBagLayout();
		gbl_btns.columnWidths = new int[]{85, 85, 39, 0};
		gbl_btns.rowHeights = new int[]{23, 0};
		gbl_btns.columnWeights = new double[]{0.0, 0.0, 0.0, Double.MIN_VALUE};
		gbl_btns.rowWeights = new double[]{1.0, Double.MIN_VALUE};
		btns.setLayout(gbl_btns);
		
		JButton changeModeBtn = new JButton("모드 변경");
		GridBagConstraints gbc_changeModeBtn = new GridBagConstraints();
		gbc_changeModeBtn.anchor = GridBagConstraints.WEST;
		gbc_changeModeBtn.insets = new Insets(0, 0, 0, 5);
		gbc_changeModeBtn.gridx = 0;
		gbc_changeModeBtn.gridy = 0;
		btns.add(changeModeBtn, gbc_changeModeBtn);
		
		JButton startBtn = new JButton("게임 시작\t");
		GridBagConstraints gbc_startBtn = new GridBagConstraints();
		gbc_startBtn.anchor = GridBagConstraints.WEST;
		gbc_startBtn.insets = new Insets(0, 0, 0, 5);
		gbc_startBtn.gridx = 1;
		gbc_startBtn.gridy = 0;
		btns.add(startBtn, gbc_startBtn);
		
		JButton exitBtn = new JButton("X");
		exitBtn.setHorizontalAlignment(SwingConstants.RIGHT);
		GridBagConstraints gbc_exitBtn = new GridBagConstraints();
		gbc_exitBtn.anchor = GridBagConstraints.WEST;
		gbc_exitBtn.gridx = 2;
		gbc_exitBtn.gridy = 0;
		btns.add(exitBtn, gbc_exitBtn);
		exitBtn.addActionListener(e -> {
			if (SwingUtilities.getWindowAncestor(this) instanceof ClientFrame frame) {
				frame.requestLeaveRoom();
			}
		});
		
		JPanel inputPanel = new JPanel();
		inputPanel.setPreferredSize(new Dimension(10, 44));
		add(inputPanel, BorderLayout.SOUTH);
		GridBagLayout gbl_inputPanel = new GridBagLayout();
		gbl_inputPanel.columnWidths = new int[]{172, 24, 106, 95, 0};
		gbl_inputPanel.rowHeights = new int[] {44, 0};
		gbl_inputPanel.columnWeights = new double[]{0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE};
		gbl_inputPanel.rowWeights = new double[]{0.0, Double.MIN_VALUE};
		inputPanel.setLayout(gbl_inputPanel);
		
		userName = new JLabel("이름");
		userName.setMaximumSize(new Dimension(100, 15));
		GridBagConstraints gbc_userName = new GridBagConstraints();
		gbc_userName.insets = new Insets(0, 0, 0, 5);
		gbc_userName.gridx = 1;
		gbc_userName.gridy = 0;
		inputPanel.add(userName, gbc_userName);
		
		textField = new JTextField();
		GridBagConstraints gbc_textField = new GridBagConstraints();
		gbc_textField.insets = new Insets(0, 0, 0, 5);
		gbc_textField.gridx = 2;
		gbc_textField.gridy = 0;
		inputPanel.add(textField, gbc_textField);
		textField.setColumns(10);
		
		JButton sendBtn = new JButton("전송");
		GridBagConstraints gbc_sendBtn = new GridBagConstraints();
		gbc_sendBtn.gridx = 3;
		gbc_sendBtn.gridy = 0;
		inputPanel.add(sendBtn, gbc_sendBtn);

		ActionListener sendAction = e -> {
			if (SwingUtilities.getWindowAncestor(this) instanceof ClientFrame frame
					&& frame.sendRoomChat(textField.getText())) {
				textField.setText("");
			}
		};
		sendBtn.addActionListener(sendAction);
		textField.addActionListener(sendAction);
		
		participantList = new JList<>();
		participantList.setPreferredSize(new Dimension(130, 0));
		add(participantList, BorderLayout.WEST);
		
		JScrollPane chatScrollPane = new JScrollPane();
		add(chatScrollPane, BorderLayout.CENTER);
		
		chatArea = new JTextArea();
		chatArea.setEditable(false);
		chatScrollPane.setViewportView(chatArea);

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
	    gameModeLabel.setText("CHAIN".equals(gameMode) ? "끝말잇기" : gameMode);
	}

	public void setParticipants(String[] playerNames) {
	    participantList.setListData(playerNames);
	}
	
	public void setUserName(String username) {
		userName.setText(username);
	}

}
