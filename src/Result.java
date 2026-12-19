import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class Result extends JDialog {
    private static final long serialVersionUID = 1L;
    private final JButton returnBtn = new JButton("대기실로");
    private final JButton leaveBtn = new JButton("방 나가기");
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);

    // WindowBuilder 및 결과창 단독 미리보기용 생성자
    public Result() {
        this(null, true, new Object[0][3]);
    }

    // 서버에서 전달받은 순위와 점수를 표시하며, 결과창에서는 입력을 수정할 수 없다.
    public Result(ClientFrame owner, boolean speed, Object[][] rows) {
        super(owner, "게임 결과", true);
        setDefaultCloseOperation(owner == null ? DISPOSE_ON_CLOSE : DO_NOTHING_ON_CLOSE);
        JPanel panel = new JPanel(new BorderLayout(8, 12));
        panel.setBorder(new EmptyBorder(15, 15, 12, 15));
        setContentPane(panel);
        JLabel title = new JLabel((speed ? "문장 빨리 치기" : "끝말잇기") + " 결과", SwingConstants.CENTER);
        panel.add(title, BorderLayout.NORTH);

        String[] columns = speed ? new String[] {"순위", "참가자", "점수"}
                : new String[] {"순위", "참가자"};
        JTable table = new JTable(new DefaultTableModel(rows, columns) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int row, int column) { return false; }
        });
        table.setRowHeight(27);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFocusable(false);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.add(returnBtn);
        buttons.add(leaveBtn);
        bottom.add(statusLabel, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);
        panel.add(bottom, BorderLayout.SOUTH);

        returnBtn.addActionListener(e -> {
            if (owner != null) owner.requestReturnWait();
            else dispose();
        });
        leaveBtn.addActionListener(e -> {
            if (owner != null) owner.requestLeaveRoom();
            else dispose();
        });
        // 닫기(X) 버튼도 대기실 복귀로 처리해 서버의 결과 확인 상태와 일치시킨다.
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (owner != null && returnBtn.isEnabled()) owner.requestReturnWait();
            }
        });
        getRootPane().setDefaultButton(returnBtn);
        setSize(420, 320);
        setLocationRelativeTo(owner);
    }

    // 서버 응답이 올 때까지 중복 요청을 막는다.
    public void setPending(boolean pending) {
        returnBtn.setEnabled(!pending);
        leaveBtn.setEnabled(!pending);
        statusLabel.setText(pending ? "서버 응답을 기다리는 중..." : " ");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Result().setVisible(true));
    }
}