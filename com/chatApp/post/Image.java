package com.chatApp.post;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.sql.Connection;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;

import com.chatApp.enums.ChatType;

import com.chatApp.helper.Helper;
import com.chatApp.users.ConnectedUsers;
import com.chatApp.workers.Worker;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.AndroidConfig;


class Image {

    private final ConnectedUsers connectedUsers = ConnectedUsers.getUsers();

    protected void imageMessage(InputStream inStream, OutputStream outStream, Connection conn){
        Socket receiverSocket = null;
        int chat_id = 0;

        try{
            
            // SENDER AND CHAT
            int sender_id = Helper.format32IntoOne(inStream);
            chat_id = Helper.format32IntoOne(inStream);

            // MESSAGE TYPE
            ChatType type = ChatType.getChatCode(inStream.read());
            int is_group = type == ChatType.GROUP ? 1 : type == ChatType.SINGLE ? 0 : 0;
            boolean group = is_group == 1;
        

            // SENDER - RECEIVER
            int group_id = Helper.format32IntoOne(inStream);
            int receiver_id = Helper.format32IntoOne(inStream);

            // main data
            int imageLen = Helper.format32IntoOne(inStream);
            byte[] imageBytes = inStream.readNBytes(imageLen);

            Map<String, Object> data = new HashMap<>();

            data.put("sender_id", sender_id);
            data.put("group_id", group_id);
            data.put("receiver_id", receiver_id);
            

            String path = "media/chat/images/url/" + "image" + UUID.randomUUID().toString() + ".png";

            String thumbnail_path = "media/chat/images/thumbnail/" + "thumb" + UUID.randomUUID().toString() + ".jpg";

            Helper.createFile(path, imageBytes);
            Helper.createThumbnailImage(imageBytes, 200, 200, thumbnail_path);

            data.put("file_type", "");
            data.put("file_name", "");
            data.put("sub_path", thumbnail_path);
            data.put("main_path", path);
            data.put("file_offset", 0);
            data.put("file_delivered", 0);
            data.put("is_group", is_group);
            data.put("message_type", "image");
            data.put("content", "");

            Map<String, Object> isInserted = Helper.storeMessageIntoChat(data, conn);

            boolean inserted = (boolean) isInserted.get("inserted");

            if(inserted){
                int table_id = (int) isInserted.get("table_id");
                Helper.sendConfirmation(outStream, chat_id, "image", path);
                if(group){
                    List<Integer> users = Helper.getGroupUsers(sender_id, group_id, conn);
                    
                    if(!users.isEmpty()){
                        for(int id: users){
                            Socket sock = null;
                            imageMessageHelper(sender_id, table_id, group_id, id, group, thumbnail_path, path, sock, conn);
                        }
                    }else{
                        System.out.println("group members are empty");
                    }

                }else{
                    imageMessageHelper(sender_id, table_id, group_id, receiver_id, group, thumbnail_path, path,receiverSocket, conn);
                }
            }else{
                throw new Exception("message isn't stored");
            }

        }catch(Exception err){
            Helper.sendRetryMessage(outStream, chat_id);
            System.out.println("imageMessage: " + err.getMessage());
        }        
    }
    
    protected void imageMessageHelper(int sender_id, int table_id, int group_id, int receiver_id, boolean group, String thumbnail_path, String path, Socket sock, Connection conn){
        try{

            Map<String, Object> receiverUser = Helper.aliveMessage(sock, receiver_id, connectedUsers);

            if(receiverUser != null){
                boolean isAlive = (boolean) receiverUser.get("isAlive");
                if(isAlive){
                    OutputStream newOut = (OutputStream) receiverUser.get("out");
                    sendImageMessage(sender_id, table_id, group_id, receiver_id, group, thumbnail_path, path, newOut);   
                }else{
                    throw new Exception("user isn't alive");
                }
            }else{
                throw new Exception("receiver user is null");
            }

        }catch(Exception err){
            try{
                String token = Helper.getReceiverToken(receiver_id, conn);
                int file_len = (int) new File(path).length();

                Map<String, String> map = new HashMap<>(){{
                    put("sender_id", String.valueOf(sender_id));
                    put("table_id", String.valueOf(table_id));
                    put("group_id", String.valueOf(group_id));
                    put("receiver_id", String.valueOf(receiver_id));
                    put("group", String.valueOf(group ? ChatType.GROUP.getCode() : ChatType.SINGLE.getCode()));
                    put("msg_type", "image");
                    put("thumbnail_url", thumbnail_path);
                    put("main_url", path);
                    put("file_len", String.valueOf(file_len));
                }};

                Helper.sendDataViaFirebase(map, token);
            }catch(Exception e){}

            System.out.println("imageMessageHelper: " + err.getMessage());
        }
    }
  
    protected void sendImageMessage(int sender_id, int table_id, int group_id, int receiver_id, boolean group, String thumbnail_path, String path, OutputStream outStream) throws Exception{
        
        Worker.getPool().getIdleThread().execute(() ->{
            try{
                outStream.write(ChatType.IMAGE_MESSAGE.getCode());
                Helper.sendInto32Bit(outStream, sender_id);
                Helper.sendInto32Bit(outStream, table_id);
                Helper.sendInto32Bit(outStream, group_id);
                Helper.sendInto32Bit(outStream, receiver_id);

                if(group){
                    outStream.write(ChatType.GROUP.getCode());
                }else{
                    outStream.write(ChatType.SINGLE.getCode());
                }

                byte[] thumb_bytes = Files.readAllBytes(new File(thumbnail_path).toPath());
                byte[] url_bytes = path.getBytes();

                Helper.sendInto32Bit(outStream, thumb_bytes.length);

                outStream.write(thumb_bytes);
                
                Helper.sendInto32Bit(outStream, url_bytes.length);
                outStream.write(url_bytes);
                
                Helper.sendInto32Bit(outStream, (int) new File(path).length());

                outStream.flush();
            }catch(Exception err){
                System.out.println("sendImageMessag: " + err.getMessage());
            }
        });

    }
}
