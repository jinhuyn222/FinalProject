import javax.swing.JPanel;
import javax.swing.JLabel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JInternalFrame;
import javax.swing.JSplitPane;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import java.awt.Dimension;
import java.awt.Component;
import javax.swing.JScrollPane;
import javax.swing.BoxLayout;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import javax.swing.JDesktopPane;
import javax.swing.JList;

public class Lobby extends JPanel {

	private static final long serialVersionUID = 1L;
	private final JList<String> roomList = new JList<>();
	private int[] roomIds = new int[0]; // 방 아이디 목록

	/**
	 * Create the panel.
	 */
	public Lobby() {
		setPreferredSize(new Dimension(580, 430));
		setLayout(new BorderLayout(0, 0));
		
		JPanel title = new JPanel();
		title.setPreferredSize(new Dimension(10, 48));
		add(title, BorderLayout.NORTH);
		title.setLayout(new BorderLayout(0, 0));
		
		JLabel titleLabel = new JLabel("IPAddress : 방목록");
		titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
		titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
		title.add(titleLabel, BorderLayout.CENTER);
		
		JPanel btnPanel = new JPanel();
		title.add(btnPanel, BorderLayout.EAST);
		
		JButton reflashBtn = new JButton("갱신");
		btnPanel.add(reflashBtn);
		reflashBtn.addActionListener(e -> {
		    if (SwingUtilities.getWindowAncestor(Lobby.this) instanceof ClientFrame frame) {
		        frame.requestRoomList();
		    }
		});
		
		JButton craeteBtn = new JButton("생성");
		btnPanel.add(craeteBtn);
		
		JButton enterBtn = new JButton("입장");
		btnPanel.add(enterBtn);
		
		roomList.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);

		enterBtn.addActionListener(e -> {
		    int selectedIndex = roomList.getSelectedIndex();

		    if (selectedIndex >= 0
		            && SwingUtilities.getWindowAncestor(Lobby.this) instanceof ClientFrame frame) {
		        frame.joinRoom(roomIds[selectedIndex]);
		    }
		});
		
		craeteBtn.addActionListener(new ActionListener() {
		    @Override
		    public void actionPerformed(ActionEvent e) {//버튼 클릭시 방생성 창 생성
		    	if (SwingUtilities.getWindowAncestor(Lobby.this) instanceof ClientFrame frame) {//프레임 알아내기
		    	    CreateRoom dialog = new CreateRoom(frame);
		    	    dialog.setDefaultCloseOperation(CreateRoom.DISPOSE_ON_CLOSE);
		    	    dialog.setModal(true);
		    	    dialog.setLocationRelativeTo(frame);
		    	    dialog.setVisible(true);
		    	}
		    }
		});
		
		JScrollPane scrollPane = new JScrollPane();
		scrollPane.setPreferredSize(new Dimension(320, 2));
		add(scrollPane, BorderLayout.CENTER);
		
		scrollPane.setViewportView(roomList);
		
		JDesktopPane desktopPane = new JDesktopPane();
		add(desktopPane, BorderLayout.SOUTH);

	}
	
	public void setRoomList(String[] roomRows, int[] roomIds) {
	    this.roomIds = roomIds;
	    roomList.setListData(roomRows);
	}

}
