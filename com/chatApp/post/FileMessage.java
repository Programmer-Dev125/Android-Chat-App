package com.chatApp.post;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.AndroidConfig;


import com.chatApp.enums.ChatType;
import com.chatApp.enums.ExtensionType;

import com.chatApp.helper.Helper;
import com.chatApp.users.ConnectedUsers;
import com.chatApp.workers.Worker;

class FileMessage {

    private final ConnectedUsers connectedUsers = ConnectedUsers.getUsers();

    protected void fileMessage(InputStream  inStream, OutputStream outStream, Connection conn){
        Socket receiverSocket = null;
        int chat_id = 0;

        try{

            // SENDER - CHAT_ID(user)
            int sender_id = Helper.format32IntoOne(inStream);
            chat_id = Helper.format32IntoOne(inStream);

            // GROUP - SINGLE
            ChatType type = ChatType.getChatCode(inStream.read());
            int is_group = type == ChatType.GROUP ? 1 : type == ChatType.SINGLE ? 0 : 0;
            boolean group = is_group == 1;

            int group_id = Helper.format32IntoOne(inStream);
            int receiver_id = Helper.format32IntoOne(inStream);

            // file name
            int file_name_len = Helper.format32IntoOne(inStream);
            byte[] file_name = inStream.readNBytes(file_name_len);
            String filename = new String(file_name, "utf-8");
            
            // mimetype
            int mime_type_len = Helper.format32IntoOne(inStream);
            byte[] mime_type = inStream.readNBytes(mime_type_len);
            String mimetype = new String(mime_type, "utf-8");

            int fileLen = Helper.format32IntoOne(inStream);
            byte[] file_bytes = inStream.readNBytes(fileLen);

            String random = UUID.randomUUID().toString();
            String path = "media/chat/files/" + "file" + random + ExtensionType.getType(mimetype);

            Helper.createFile(path, file_bytes);

            Map<String, Object> data = new HashMap<>();

            data.put("sender_id", sender_id);
            data.put("group_id", group_id);
            data.put("receiver_id", receiver_id);
            data.put("file_type", mimetype);
            data.put("file_name", filename);
            data.put("sub_path", "");
            data.put("main_path", path);
            data.put("file_offset", 0);
            data.put("file_delivered", 0);
            data.put("is_group", is_group);
            data.put("message_type", "file");
            data.put("content", "");

            Map<String, Object> isInserted = Helper.storeMessageIntoChat(data, conn);

            boolean inserted = (boolean) isInserted.get("inserted");

            if(inserted){
                int table_id = (int) isInserted.get("table_id");
                Helper.sendConfirmation(outStream, chat_id, "file", path);
                if(group){
                    List<Integer> users = Helper.getGroupUsers(sender_id, group_id, conn);
                    if(!users.isEmpty()){
                        for(int id: users){
                            Socket sock = null;
                            fileMessageHelper(sender_id, table_id, group_id, id, group, file_name, mime_type, path, sock, conn);
                        }
                    }else{
                        System.out.println("group members are empty");
                    }
                }else{
                    fileMessageHelper(sender_id, table_id, group_id, receiver_id, group, file_name, mime_type, path, receiverSocket, conn);
                }
            }else{
                throw new Exception("message not inserted");
            }

        }catch(Exception err){
            Helper.sendRetryMessage(outStream, chat_id);
            System.out.println("fileMessage: " + err.getMessage());
        }
    }

    protected void fileMessageHelper(int sender_id, int table_id, int group_id, int receiver_id, boolean group, byte[] file_name, byte[] mime_type, String path, Socket sock, Connection conn){
        try{

            Map<String, Object> receiverUser = Helper.aliveMessage(sock, receiver_id, connectedUsers);
            if(receiverUser != null){
                boolean isAlive = (boolean) receiverUser.get("isAlive");
                if(isAlive){
                    OutputStream newOut = (OutputStream) receiverUser.get("out");
                    sendFileMessage(sender_id, table_id, group_id, receiver_id, group, file_name, mime_type, path, newOut);
                }else{
                    throw new Exception("user isn't alive");
                }
            }else{
                throw new Exception("receiver user is null");
            }

        }catch(Exception err){
            String token = Helper.getReceiverToken(receiver_id, conn);
            
            int file_len = (int) new File(path).length();

            // store message into firebase server
            Map<String, String> data = new HashMap<>(){{
                put("sender_id", String.valueOf(sender_id));
                put("table_id", String.valueOf(table_id));
                put("group_id", String.valueOf(group_id));
                put("receiver_id", String.valueOf(receiver_id));
                put("group", String.valueOf(group ? ChatType.GROUP.getCode() : ChatType.SINGLE.getCode()));
                put("msg_type", "file");
                put("main_url", path);
                put("file_len", String.valueOf(file_len));
                put("file_type", new String(mime_type, StandardCharsets.UTF_8));
                put("file_name", new String(file_name, StandardCharsets.UTF_8));
            }};
            
            Helper.sendDataViaFirebase(data, token);

            System.out.println("fileMessageHelper: " + err.getMessage());
        }
    }

    protected void sendFileMessage(int sender_id, int table_id, int group_id, int receiver_id, boolean group, byte[] file_name, byte[] mime_type, String path, OutputStream outStream) throws Exception{
        
        Worker.getPool().getIdleThread().execute(() ->{
            try{

                outStream.write(ChatType.FILE_MESSAGE.getCode());
                
                Helper.sendInto32Bit(outStream, sender_id);
                Helper.sendInto32Bit(outStream, table_id);
                Helper.sendInto32Bit(outStream, group_id);
                Helper.sendInto32Bit(outStream, receiver_id);
                
                if(group){
                    outStream.write(ChatType.GROUP.getCode());
                }else{
                    outStream.write(ChatType.SINGLE.getCode());
                }

                Helper.sendInto32Bit(outStream, file_name.length);
                outStream.write(file_name);

                Helper.sendInto32Bit(outStream, mime_type.length);
                outStream.write(mime_type);

                byte[] path_bytes = path.getBytes();
            
                Helper.sendInto32Bit(outStream, path_bytes.length);
                outStream.write(path_bytes);

                int file_len = (int) new File(path).length();

                Helper.sendInto32Bit(outStream, file_len);

                outStream.flush();
                
            }catch(Exception err){
                System.out.println("sendFileMessage bgThread: " + err.getMessage());
            }
        });
        
    }
}
