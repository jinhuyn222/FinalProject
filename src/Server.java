//JavaChatServer.java (Java Chatting Server)

import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UTFDataFormatException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Vector;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

public class Server extends JFrame {

    private static final long serialVersionUID = 1L;
    private JPanel contentPane;
    JTextArea textArea;
    private JTextField txtPortNumber;

    private ServerSocket socket; // 서버소켓
    private Socket client_socket; // accept() 에서 생성된 client 소켓, AcceptServer에서 지역변수로 선언해도 됩니다. 
    private Vector<UserService> UserVec = new Vector<>(); // 연결된 사용자를 저장할 벡터, ArrayList와 같이 동적 배열을 만들어주는 컬렉션 객체
    private final Map<Integer, Room> rooms = new HashMap<>();
    private int nextRoomId = 1;
    private int nextPlayerId = 1;
    
    private static final int BUF_LEN = 128; // Windows 처럼 BUF_LEN 을 정의

    /**
     * Launch the application.
     */
    public static void main(String[] args) {   // 스윙 비주얼 디자이너를 이용해 GUI를 만들면 자동으로 생성되는 main 함수
        EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    Server frame = new Server();      // JavaChatServer 클래스의 객체 생성
                    frame.setVisible(true);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public Server() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setBounds(100, 100, 338, 386);
        contentPane = new JPanel();
        contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
        setContentPane(contentPane);
        contentPane.setLayout(null);

        JScrollPane scrollPane = new JScrollPane();
        scrollPane.setBounds(12, 10, 300, 244);
        contentPane.add(scrollPane);

        textArea = new JTextArea();
        textArea.setEditable(false);
        scrollPane.setViewportView(textArea);

        JLabel lblNewLabel = new JLabel("Port Number");
        lblNewLabel.setBounds(12, 264, 87, 26);
        contentPane.add(lblNewLabel);

        txtPortNumber = new JTextField();
        txtPortNumber.setHorizontalAlignment(SwingConstants.CENTER);
        txtPortNumber.setText("30000");
        txtPortNumber.setBounds(111, 264, 199, 26);
        contentPane.add(txtPortNumber);
        txtPortNumber.setColumns(10);

        JButton btnServerStart = new JButton("Server Start");
        btnServerStart.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                try {
                    socket = new ServerSocket(Integer.parseInt(txtPortNumber.getText()));
                } catch (NumberFormatException | IOException e1) {
                    e1.printStackTrace();
                }
                AppendText("Chat Server Running..");
                btnServerStart.setText("Chat Server Running..");
                btnServerStart.setEnabled(false); // 서버를 더이상 실행시키지 못 하게 막는다
                txtPortNumber.setEnabled(false); // 더이상 포트번호 수정못 하게 막는다
                AcceptServer accept_server = new AcceptServer();   // 멀티 스레드 객체 생성
                accept_server.start();
            }
        });
        btnServerStart.setBounds(12, 300, 300, 35);
        contentPane.add(btnServerStart);
    }

    
    // 새로운 참가자 accept() 하고 user thread를 새로 생성한다. 한번 만들어서 계속 사용하는 스레드
    class AcceptServer extends Thread {
        public void run() {
            while (true) { // 사용자 접속을 계속해서 받기 위해 while문
                try {
                    AppendText("Waiting clients ...");
                    client_socket = socket.accept(); // accept가 일어나기 전까지는 무한 대기중
                    AppendText("새로운 참가자 from " + client_socket);
                    // User 당 하나씩 Thread 생성
                    UserService new_user = new UserService(client_socket);
                   
                    
                    new_user.start(); // 만든 객체의 스레드 실행
                } catch (IOException e) {
                    AppendText("!!!! accept 에러 발생... !!!!");
                }
            }
        }
    }
    // 지금은 보다 심플한 코드를 위해 서버는 계속 켜져 있는 것으로 가정하였으나(AcceptServer 스레스 종료 X)
    // 서버를 정상적으로 종료하고 싶은 경우, 서버 GUI에 종료 버튼을 만들어 서버소켓을 닫는 스레드를 추가로 만들거나,
    // 또는 GUI 창이 닫히는 순간(addWindowListener의 windowClosing 메서드 등에서)
    // ServerSocket.close()를 호출하여 accept()를 깨워서 AcceptServer를 종료하는 방법이나 플래그 신호 사용 방법 등이 있을 수 있음
    
    
    //JtextArea에 문자열을 출력해 주는 기능을 수행하는 맴버 함수
    public void AppendText(String str) {
        textArea.append(str + "\n");   //전달된 문자열 str을 textArea에 추가
        textArea.setCaretPosition(textArea.getText().length());  // textArea의 커서(캐럿) 위치를 텍스트 영역의 마지막으로 이동
    }

    
    // User 당 생성되는 Thread, 유저의 수만큼 스레스 생성
    // 이 UserService 스레드는 '소켓 객체'를 이용해서 실제 특정 유저와 메시지를 주고 받는 기능을 수행하는 스레드
    // 이 스레드 클래스의 run() 메소드 안의 dis.readUTF()에서 대기하다가 메시지가 들어오면 -> Write All로 전체 접속한 사용자한테 전송(단톡방) 
    class UserService extends Thread {
    	//참고로 서버와 클라이언트 사이의 1:1 채팅이 아니기 때문에 
    	//(서버에서는) 서버가 스스로 메시지를 먼저 보낼 일이 없으니(한 클라이언트한테 받은 메시지를 다른 클라이언트들한테 전달만 하면 됩니다)
    	//따라서 run() 안에 작성되어 있는 '보내는 기능을 수행하는 코드'와 '받는 기능을 수행하는 코드'를 이 서버에서는 스레드로 분리할 필요가 없음
    	
        private InputStream is;
        private OutputStream os;
        private DataInputStream dis;
        private DataOutputStream dos;
        private Socket client_socket;
        private final Vector<UserService> user_vc; // 제네릭 타입 사용
        private String UserName = "";
        private int playerId;
        private int currentRoomId = 0;//0이면 소속 방 없음

        public UserService(Socket client_socket) {
            // 매개변수로 넘어온 소켓 객체 저장 
            this.client_socket = client_socket;
            this.user_vc = UserVec;
            try {
                is = client_socket.getInputStream();
                dis = new DataInputStream(is);
                os = client_socket.getOutputStream();
                dos = new DataOutputStream(os);  
            } catch (Exception e) {
                AppendText("userService error");
            }
        }


        public void logout() {
            synchronized (rooms) {
                if (!UserVec.remove(this)) {
                    return;
                }
                leaveCurrentRoom(false);
            }
            AppendText("사용자 퇴장. 현재 참가자 수 " + UserVec.size());
        }

        public void WriteOne(String message) {
            try {
                synchronized (dos) {
                    dos.writeUTF(message);
                    dos.flush();
                }
            } catch (UTFDataFormatException e) {
                AppendText("메시지가 너무 깁니다.");
            } catch (IOException e) {
                closeClient();
            }
        }

        private void closeClient() {
            try {
                client_socket.close();
            } catch (IOException e) {
                AppendText("연결을 닫지 못했습니다: " + e.getMessage());
            }
        }

        // 방 구성과 알림 전송 순서는 rooms 잠금으로 맞춘다.
        private List<UserService> roomUsers(int roomId) {
            List<UserService> users = new ArrayList<>();
            for (UserService user : UserVec.toArray(new UserService[0])) {
                if (user.currentRoomId == roomId) {
                    users.add(user);
                }
            }
            return users;
        }

        private void sendRoomUpdate(Room room, String notice) {
            List<UserService> users = roomUsers(room.getId());
            int hostId = 0;
            StringBuilder participants = new StringBuilder();

            for (UserService user : users) {
                participants.append(' ').append(user.playerId).append(':').append(user.UserName);
                if (room.isHost(user.UserName)) {
                    hostId = user.playerId;
                }
            }

            String state = "/ROOM_STATE " + room.getId() + " " + room.getMode()
                    + " " + room.getState() + " " + hostId + participants;
            for (UserService user : users) {
                user.WriteOne(state);
                user.WriteOne(notice);
            }
        }

        private void leaveCurrentRoom(boolean sendAck) {
            Room room = rooms.get(currentRoomId);
            if (room == null) {
                return;
            }

            currentRoomId = 0;
            room.leave(UserName);
            if (sendAck) {
                WriteOne("/LEAVE_OK");
            }

            if (room.getPlayerNames().length == 0) {
                rooms.remove(room.getId());
            } else {
                sendRoomUpdate(room, "/ROOM_NOTICE LEAVE " + UserName);
            }
        }

        private boolean login() throws IOException {
            String[] args = dis.readUTF().trim().split(" ");

            if (args.length != 2 || !"/login".equals(args[0])
                    || args[1].chars().anyMatch(Character::isWhitespace)) {
                dos.writeUTF("이름에 공란을 제외해 주세요");
                return false;
            }

            String nickname = args[1];

            synchronized (UserVec) {//동시 접속시 중복 가능을 방지하기 위한 동기화
                for (int i = 0; i < UserVec.size(); i++) {
                    if (nickname.equals(UserVec.get(i).UserName)) {
                        dos.writeUTF("중복된 닉네임입니다.");
                        return false;
                    }
                }

                UserName = nickname;
                playerId = nextPlayerId++;
                dos.writeUTF("LOGIN_OK");
                UserVec.add(this);
                AppendText("사용자 입장. 현재 참가자 수 " + UserVec.size());
            }

            return true;
        }
        
        
        @Override
        public void run() {
            try {
                if (!login()) {
                    return;
                }

                while (true) {
                    String msg = dis.readUTF().trim();
                    AppendText(msg);
                    String[] args = msg.split(" ");

                    switch (args[0]) {
                        case "/CREATE_ROOM": {
                            String roomName = msg.substring("/CREATE_ROOM".length()).trim();
                            synchronized (rooms) {
                                if (roomName.isEmpty() || currentRoomId != 0) {
                                    WriteOne("/ROOM_CREATE_FAIL");
                                    break;
                                }

                                int roomId = nextRoomId++;
                                Room room = new Room(roomId, roomName, "CHAIN", 5, UserName);
                                rooms.put(roomId, room);
                                currentRoomId = roomId;

                                WriteOne("/ROOM_CREATE_OK " + roomId);
                                sendRoomUpdate(room, "/ROOM_NOTICE JOIN " + UserName);
                            }
                            break;
                        }

                        case "/ROOM_LIST": {
                            List<String> roomMessages = new ArrayList<>();
                            synchronized (rooms) {
                                for (Room room : rooms.values()) {
                                    roomMessages.add(room.toRoomInfoMessage());
                                }
                            }

                            synchronized (dos) {
                                dos.writeUTF("/ROOM_LIST_OK " + roomMessages.size());
                                for (String roomMessage : roomMessages) {
                                    dos.writeUTF(roomMessage);
                                }
                                dos.flush();
                            }
                            break;
                        }

                        case "/JOIN_ROOM": {
                            if (args.length != 2 || currentRoomId != 0) {
                                WriteOne("/ROOM_JOIN_FAIL");
                                break;
                            }

                            int joinRoomId;
                            try {
                                joinRoomId = Integer.parseInt(args[1]);
                            } catch (NumberFormatException e) {
                                WriteOne("/ROOM_JOIN_FAIL");
                                break;
                            }

                            synchronized (rooms) {
                                Room room = rooms.get(joinRoomId);
                                if (room == null || !room.tryJoin(UserName)) {
                                    WriteOne("/ROOM_JOIN_FAIL");
                                    break;
                                }

                                currentRoomId = joinRoomId;
                                String[] playerNames = room.getPlayerNames();
                                synchronized (dos) {
                                    dos.writeUTF("/ROOM_JOIN_OK " + joinRoomId + " "
                                            + room.getMode() + " " + playerNames.length);
                                    dos.writeUTF(room.getName());
                                    dos.writeUTF(room.getHostName());
                                    for (String playerName : playerNames) {
                                        dos.writeUTF(playerName);
                                    }
                                    dos.flush();
                                }

                                sendRoomUpdate(room, "/ROOM_NOTICE JOIN " + UserName);
                            }
                            break;
                        }

                        case "/CHAT": {
                            String body = msg.substring("/CHAT".length()).trim();
                            synchronized (rooms) {
                                if (currentRoomId != 0 && !body.isEmpty()) {
                                    String message = "/CHAT_MSG " + playerId + " " + body;
                                    for (UserService user : roomUsers(currentRoomId)) {
                                        user.WriteOne(message);
                                    }
                                }
                            }
                            break;
                        }

                        case "/LEAVE_ROOM":
                            synchronized (rooms) {
                                leaveCurrentRoom(true);
                            }
                            break;

                        case "/exit":
                            return;

                        case "/list":
                            WriteOne("**현재 참가자 목록**\n");
                            for (UserService user : user_vc.toArray(new UserService[0])) {
                                WriteOne("- " + user.UserName + "\n");
                            }
                            break;

                        default:
                            break;
                    }
                }
            } catch (IOException e) {
                if (!client_socket.isClosed() && !(e instanceof java.io.EOFException)) {
                    AppendText("연결 오류: " + e.getMessage());
                }
            } finally {
                closeClient();
                logout();
            }
        }
    }
}
