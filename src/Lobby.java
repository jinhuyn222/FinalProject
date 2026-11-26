import javax.swing.JPanel;
import javax.swing.JLabel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JInternalFrame;
import javax.swing.JSplitPane;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import java.awt.Dimension;
import java.awt.Component;
import javax.swing.JScrollPane;
import javax.swing.BoxLayout;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import javax.swing.JDesktopPane;

public class Lobby extends JPanel {

	private static final long serialVersionUID = 1L;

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
		
		JButton reflashBtn = new JButton("@");
		btnPanel.add(reflashBtn);
		
		JButton craeteBtn = new JButton("+");
		btnPanel.add(craeteBtn);
		
		JScrollPane scrollPane = new JScrollPane();
		scrollPane.setPreferredSize(new Dimension(320, 2));
		add(scrollPane, BorderLayout.CENTER);
		
		JPanel panel = new JPanel();
		panel.setPreferredSize(new Dimension(320, 10));
		scrollPane.setViewportView(panel);
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		
		JButton btnNewButton = new JButton("New button");
		btnNewButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
			}
		});
		btnNewButton.setMaximumSize(new Dimension(520, 48));
		btnNewButton.setAlignmentX(Component.CENTER_ALIGNMENT);
		panel.add(btnNewButton);
		
		JDesktopPane desktopPane = new JDesktopPane();
		add(desktopPane, BorderLayout.SOUTH);

	}

}
