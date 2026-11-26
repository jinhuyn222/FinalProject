import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import javax.swing.JLabel;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import javax.swing.JTextField;
import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.FlowLayout;
import javax.swing.JProgressBar;
import java.awt.Component;
import javax.swing.SwingConstants;
import java.awt.Font;
import javax.swing.border.EmptyBorder;

public class Game extends JPanel {

	private static final long serialVersionUID = 1L;
	private JTextField textField;

	/**
	 * Create the panel.
	 */
	public Game() {
		setBorder(new EmptyBorder(0, 30, 0, 30));
		setPreferredSize(new Dimension(580, 430));
		setLayout(new BorderLayout(0, 0));
		
		JPanel inputPanel = new JPanel();
		inputPanel.setPreferredSize(new Dimension(10, 44));
		add(inputPanel, BorderLayout.SOUTH);
		GridBagLayout gbl_inputPanel = new GridBagLayout();
		gbl_inputPanel.columnWidths = new int[]{172, 24, 106, 95, 0};
		gbl_inputPanel.rowHeights = new int[] {44, 0};
		gbl_inputPanel.columnWeights = new double[]{0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE};
		gbl_inputPanel.rowWeights = new double[]{0.0, Double.MIN_VALUE};
		inputPanel.setLayout(gbl_inputPanel);
		
		JLabel userName = new JLabel("이름");
		userName.setMaximumSize(new Dimension(100, 15));
		GridBagConstraints gbc_userName = new GridBagConstraints();
		gbc_userName.insets = new Insets(0, 0, 0, 5);
		gbc_userName.gridx = 1;
		gbc_userName.gridy = 0;
		inputPanel.add(userName, gbc_userName);
		
		textField = new JTextField();
		textField.setColumns(10);
		GridBagConstraints gbc_textField = new GridBagConstraints();
		gbc_textField.insets = new Insets(0, 0, 0, 5);
		gbc_textField.gridx = 2;
		gbc_textField.gridy = 0;
		inputPanel.add(textField, gbc_textField);
		
		JButton sendBtn = new JButton("New button");
		GridBagConstraints gbc_sendBtn = new GridBagConstraints();
		gbc_sendBtn.gridx = 3;
		gbc_sendBtn.gridy = 0;
		inputPanel.add(sendBtn, gbc_sendBtn);
		
		JPanel headerPanel = new JPanel();
		headerPanel.setPreferredSize(new Dimension(10, 96));
		add(headerPanel, BorderLayout.NORTH);
		headerPanel.setLayout(new BorderLayout(0, 0));
		
		JLabel promptLabel = new JLabel("제시어");
		promptLabel.setFont(new Font("굴림", Font.BOLD, 32));
		promptLabel.setHorizontalAlignment(SwingConstants.CENTER);
		promptLabel.setPreferredSize(new Dimension(36, 44));
		headerPanel.add(promptLabel, BorderLayout.NORTH);
		
		JLabel turnLabel = new JLabel("이름");
		turnLabel.setHorizontalAlignment(SwingConstants.CENTER);
		turnLabel.setPreferredSize(new Dimension(24, 24));
		headerPanel.add(turnLabel, BorderLayout.CENTER);
		
		JProgressBar timerBar = new JProgressBar();
		timerBar.setPreferredSize(new Dimension(200, 14));
		headerPanel.add(timerBar, BorderLayout.SOUTH);
		
		JScrollPane chatScrollPane = new JScrollPane();
		add(chatScrollPane, BorderLayout.CENTER);
		
		JTextArea chatArea = new JTextArea();
		chatScrollPane.setViewportView(chatArea);

	}

}
