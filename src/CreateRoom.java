import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.GridBagLayout;
import javax.swing.JLabel;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import javax.swing.JTextField;
import java.awt.GridLayout;

public class CreateRoom extends JDialog {

	private static final long serialVersionUID = 1L;
	private final JPanel contentPanel = new JPanel();
	private JTextField roomNametxt;
	private JTextField passwordTxt;

	/**
	 * Launch the application.
	 */
	public static void main(String[] args) {
		try {
			CreateRoom dialog = new CreateRoom();
			dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
			dialog.setVisible(true);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * Create the dialog.
	 */
	public CreateRoom() {
		setBounds(100, 100, 450, 300);
		getContentPane().setLayout(new BorderLayout());
		contentPanel.setBorder(new EmptyBorder(5, 5, 5, 5));
		getContentPane().add(contentPanel, BorderLayout.CENTER);
		GridBagLayout gbl_contentPanel = new GridBagLayout();
		gbl_contentPanel.columnWidths = new int[]{213, 213, 0};
		gbl_contentPanel.rowHeights = new int[]{110, 110, 0};
		gbl_contentPanel.columnWeights = new double[]{0.0, 0.0, Double.MIN_VALUE};
		gbl_contentPanel.rowWeights = new double[]{0.0, 0.0, Double.MIN_VALUE};
		contentPanel.setLayout(gbl_contentPanel);
		{
			JLabel roomName = new JLabel("방 이름");
			GridBagConstraints gbc_roomName = new GridBagConstraints();
			gbc_roomName.insets = new Insets(0, 0, 5, 5);
			gbc_roomName.gridx = 0;
			gbc_roomName.gridy = 0;
			contentPanel.add(roomName, gbc_roomName);
		}
		{
			roomNametxt = new JTextField();
			GridBagConstraints gbc_roomNametxt = new GridBagConstraints();
			gbc_roomNametxt.insets = new Insets(0, 0, 5, 0);
			gbc_roomNametxt.gridx = 1;
			gbc_roomNametxt.gridy = 0;
			contentPanel.add(roomNametxt, gbc_roomNametxt);
			roomNametxt.setColumns(10);
		}
		{
			JLabel password = new JLabel("비밀번호");
			GridBagConstraints gbc_password = new GridBagConstraints();
			gbc_password.insets = new Insets(0, 0, 0, 5);
			gbc_password.gridx = 0;
			gbc_password.gridy = 1;
			contentPanel.add(password, gbc_password);
		}
		{
			passwordTxt = new JTextField();
			GridBagConstraints gbc_passwordTxt = new GridBagConstraints();
			gbc_passwordTxt.gridx = 1;
			gbc_passwordTxt.gridy = 1;
			contentPanel.add(passwordTxt, gbc_passwordTxt);
			passwordTxt.setColumns(10);
		}
		{
			JPanel buttonPane = new JPanel();
			buttonPane.setLayout(new FlowLayout(FlowLayout.CENTER));
			getContentPane().add(buttonPane, BorderLayout.SOUTH);
			{
				JButton createBtn = new JButton("방 생성");
				createBtn.setActionCommand("OK");
				buttonPane.add(createBtn);
				getRootPane().setDefaultButton(createBtn);
			}
			{
				JButton cancelBtn = new JButton("돌아가기");
				cancelBtn.setActionCommand("Cancel");
				buttonPane.add(cancelBtn);
			}
		}
	}

}
