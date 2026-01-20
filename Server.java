import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Connection;
import java.io.File;
import java.io.FileInputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.util.Properties;
import java.util.List;
import java.sql.DatabaseMetaData;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.NetworkInterface;
import java.util.Enumeration;
import java.net.InetAddress;
import java.net.Inet4Address;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;


import com.chatApp.helper.Helper;
import com.chatApp.users.*;
import com.chatApp.workers.Worker;
import com.chatApp.fetch.Fetch;
import com.chatApp.enums.ChatType;
import com.chatApp.create.Create;
import com.chatApp.post.Post;
import com.chatApp.firebase.FirebaseServer;

public class Server{
    
    private static final List<String> tableNames = List.of("users", "group_table" ,"chats", "group_members", "status", "chat_cache");
    private static final Worker workers = Worker.getPool();
    private static final ConnectedUsers connectedUsers = ConnectedUsers.getUsers();
    private static boolean hasAcheived = false;
    private static Connection conn;
    private static final Create create = new Create();
    private static final Post post = new Post();
    private static final Fetch fetch = new Fetch();
    

    public static void main(String[] args){

        new FirebaseServer();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            workers.getIdleThread().shutdown();
        }));

        Properties dbProps = new Properties();

        try{
            FileInputStream stream = new FileInputStream("db.properties");
            dbProps.load(stream);

            String db = dbProps.getProperty("url");
            String user = dbProps.getProperty("user");
            String password = dbProps.getProperty("password");

            if(db == null && user == null && password == null ) return;

            conn = DriverManager.getConnection(db, user, password);

            DatabaseMetaData dbMeta = conn.getMetaData();

            for(String tableName: tableNames){
                ResultSet checkTable = dbMeta.getTables(null,null, tableName, new String[]{"TABLE"});
                if(!checkTable.next()){
                    createTable(tableName);
                }
            }
        


            ServerSocket serverSocket = new ServerSocket();

            serverSocket.bind(new InetSocketAddress("192.168.18.13", 3000));
            
            while(true){
                
                Socket socket = serverSocket.accept();

                socket.setKeepAlive(true);

                workers.getIdleThread().execute(() -> handleChat(socket));
            }
                 
             
        }catch(Exception err){
            System.out.println("main: " + err.getMessage());
        }
    
    } 

    private static void createTable(String tableName){
        workers.getIdleThread().execute(() ->{
            try{
                create.createTable(tableName, conn);
            }catch(Exception err){
                System.out.println("createTable: " + err.getMessage());
            }
        });
    }

    private static void handleChat(Socket socket){
        
            System.out.println("connected");
            
            try{
                InputStream inStream = socket.getInputStream();
                OutputStream outStream = socket.getOutputStream();
                ActiveTransfers transfers = new ActiveTransfers();

                boolean RUNNING_FLAG = true;
                
                while(RUNNING_FLAG){

                    int id = connectedUsers.getId(socket);
                    
                    try{
                        System.out.println("listening for interactions");
                        ChatType type = ChatType.getChatCode(inStream.read());
                    
                        if(type == null){
                            System.out.println("Incorrect Enum type"); // this is calling after everytime service restarts
                            RUNNING_FLAG = false;
                            connectedUsers.deleteFromId(id, socket);
                            socket.close();
                            return;
                        }
                        
                        System.out.println(type);

                        

                        switch(type){
                            
                            case TOKEN: post.storeToken(id, inStream, conn); break;

                            // User Verfication
                            case PING: Helper.checkUser(socket, inStream, outStream, false, connectedUsers, null, null); break;  
                            case PINGWITHUSER: Helper.checkUser(socket, inStream, outStream, true, connectedUsers, conn, post); break; 
                            
                            // User Login
                            case LOGIN: create.createUser(socket, inStream, conn, outStream); break;

                            // Create Group
                            case CREATEGROUP: create.createGroup(inStream, outStream, conn, id); break;
                            
                            // Fetch Users
                            case FETCH_ALL_USERS: {
                                System.out.println("FETCH_ALL_USERS: " + id);
                                fetch.fetchAllUsers(id, outStream, conn);
                            } break;

                            // FETCH UPDATED USERS
                            case FETCH_UPDATED_USERS: fetch.fetchUpdatedUsers(id, inStream, outStream, conn); break;
                            
                            // TEXT MESSAGE
                            case TEXT_MESSAGE: post.textMessage(inStream, outStream, conn); break;

                            // IMAGE MESSAGE
                            case IMAGE_MESSAGE: post.imageMessage(inStream, outStream, conn); break;

                            case FILE_MESSAGE: post.fileMessage(inStream, outStream, conn); break;

                            case FETCHGROUP: fetch.fetchGroups(inStream, outStream, conn, id); break;

                            case FETCHGROUPSONLOGIN: fetch.fetchGroupsOnLogin(outStream, inStream, conn); break;

                            // Chat MetaData
                            case CHATSEEN: System.out.println("chat seen"); break;

                            // Fetch Chats
                            case FETCHCHAT: System.out.println("fetch chats"); break;

                            // Status
                            case STORINGSTATUS: System.out.println("Store Status"); break;
                            case FETCHINGSTATUS: System.out.println("Fetching status"); break;
                            case STATUSVIEWER: System.out.println("status viewer"); break;
                                                
                            case IS_ALIVE:
                                connectedUsers.setAliveState(socket, true);
                                socket.setSoTimeout(0);
                                System.out.println("is alive state");
                                CountDownLatch latch = (CountDownLatch) connectedUsers.hasUserInList(id).get("lock");
                                if(latch != null) latch.countDown();
                                break;

                            case MESSAGE_RECEIVED:
                                {
                                    int chat_id = Helper.format32IntoOne(inStream);
                                    boolean isDeleted = Helper.deleteChatCache(id, chat_id, conn);              
                                    if(isDeleted){
                                        Helper.deleteChat(chat_id, conn);
                                    }                  
                                }
                                break;  
                            // case SEND_FULL_FILE:
                            //     {
                            //         // Chat_id
                            //         int chat_id = Helper.format32IntoOne(inStream);

                            //         // file_url
                            //         int urlLen = Helper.format32IntoOne(inStream);
                            //         String urlName = new String(inStream.readNBytes(urlLen), "utf-8");
                                    
                            //         // File offset
                            //         int offsetLen = Helper.format32IntoOne(inStream);
                                    

                            //         Future<?> thread = Worker.getPool().getIdleThread().submit(() ->{
                            //             try{
                                            
                            //                 File file = new File(urlName);
                                            

                            //                 if(file.exists()){
                                                
                            //                     outStream.write(ChatType.SEND_FULL_FILE.getCode());
                            //                     Helper.sendInto32Bit(outStream, chat_id);

                            //                     FileInputStream fileIn = new FileInputStream(file);

                            //                     fileIn.skip(offsetLen);
                                                
                            //                     if(file.length() >= offsetLen){
                            //                         outStream.write(ChatType.LAST_PACKET.getCode());
                            //                         return;
                            //                     }

                            //                     int lentoRead = (int) (file.length() - offsetLen);
                            //                     byte[] buffer = new byte[4056];
                            //                     int lenSend = 0;
                                                
                            //                     while(lenSend < lentoRead && !Thread.currentThread().isInterrupted()){

                            //                         int toSend = Math.min(200, lentoRead - lenSend);

                            //                         int read = fileIn.read(buffer, 0, toSend);
                            //                         if(read == -1){
                            //                             outStream.write(ChatType.LAST_PACKET.getCode());
                            //                             break;
                            //                         }
                            //                         outStream.write(ChatType.PACKET.getCode());
                            //                         Helper.sendInto32Bit(outStream, read);
                            //                         outStream.write(buffer, 0, read);
                            //                         lenSend += read;
                            //                     }
                                                
                            //                     outStream.flush();
                            //                 }

                            //             }catch(Exception err){
                            //                 System.out.println("handleChat SEND_FULL_IMAGE: " + err.getClass().getName() + " " + err.getMessage());
                            //             }finally{
                            //                 transfers.removeThread(chat_id);
                            //             }
                            //         });
                            //         transfers.addThread(chat_id, thread);
                            //     }   
                            //     break; 
                            //     case STOP_FILE:
                            //     {
                            //         int chat_id = Helper.format32IntoOne(inStream);
                            //         Future<?> thread = transfers.getThread(chat_id);
                            //         if(thread != null) {
                            //             if(thread.state() == Future.State.RUNNING){
                            //                 thread.cancel(true);
                            //                 transfers.removeThread(chat_id);
                            //                 outStream.write(ChatType.STOP_FILE.getCode());
                            //             }
                            //         }
                            //     }
                            //         break;
                            default:
                                System.out.println("Default label");
                                break;
                        }  
                    }catch(Exception err){
                        System.out.println("Inside handleChat: " + err.getMessage());

                        try{
                            RUNNING_FLAG = false;
                            transfers.clearAll();
                            socket.getOutputStream().write(ChatType.CLOSE.getCode());
                            socket.getOutputStream().flush();
                            socket.close();
                        }catch(Exception e){}
                    }  
                }    
            } catch(Exception err){
                System.out.println("calling main");
            }       
     }
}

