import java.awt.EventQueue;
import java.io.*;
import java.net.Socket;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Dimension;
import javax.swing.JLabel;

public class ClientFrame extends JFrame {

	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	private Socket socket;
	private DataInputStream dis;
	private DataOutputStream dos;
	
	private Lobby lobby = new Lobby();
	private Wait wait = new Wait();
	private Game game = new Game();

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
		setTitle(username);
		
		
	}
		
}
