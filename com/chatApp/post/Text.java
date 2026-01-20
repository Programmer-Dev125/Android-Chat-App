package com.chatApp.post;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.AndroidConfig;

import com.chatApp.enums.ChatType;
import com.chatApp.helper.Helper;
import com.chatApp.users.ConnectedUsers;
import com.chatApp.workers.Worker;

class Text {
    

    private final ConnectedUsers connectedUsers = ConnectedUsers.getUsers();

    protected void textMessage(InputStream inStream, OutputStream outStream, Connection conn){
                
        Socket receiverSocket = null;
        int chat_id = 0;
        try{
            
            // SENDER - CHAT_ID(user)
            int sender_id = Helper.format32IntoOne(inStream);
            chat_id = Helper.format32IntoOne(inStream);

            // Message Type GROUP - SINGLE
            ChatType type = ChatType.getChatCode(inStream.read());
            int is_group = type == ChatType.GROUP ? 1 : type == ChatType.SINGLE ? 0 : 0;
            boolean group = is_group == 1;

            // GROUP - RECEIVER
            int group_id = Helper.format32IntoOne(inStream);
            int receiver_id = Helper.format32IntoOne(inStream);

            // MAIN CONTENT
            int messageLen = Helper.format32IntoOne(inStream);
            byte[] messageBytes = inStream.readNBytes(messageLen);
            String message = new String(messageBytes, "utf-8");

            Map<String, Object> data = new HashMap<>();
            
            data.put("sender_id", sender_id);
            data.put("group_id", group_id);
            data.put("receiver_id", receiver_id);
            data.put("is_group", is_group);
            data.put("file_type", "");
            data.put("file_name", "");
            data.put("sub_path", "");
            data.put("main_path", "");
            data.put("file_offset", 0);
            data.put("file_delivered", 1);
            data.put("message_type", "text");
            data.put("content", message);
       
            
            Map<String, Object> chatInfo = Helper.storeMessageIntoChat(data, conn);
            boolean isInserted = (boolean) chatInfo.get("inserted");
            
            if(isInserted){
                int table_id = (int) chatInfo.get("table_id"); 
                Helper.sendConfirmation(outStream, chat_id, "text", null); 
                
                if(group){

                    List<Integer> users = Helper.getGroupUsers(sender_id, group_id, conn);

                    if(!users.isEmpty()){
                        for(int id: users){
                            Socket sock = null;
                            textMessageHelper(sender_id, table_id, group_id, id, group, message, sock, conn);
                        }
                    }else{
                        System.out.println("group members are empty");
                    }
                }else{                        
                    textMessageHelper(sender_id, table_id, group_id, receiver_id, group, message, receiverSocket, conn);
                }
            }else{
                throw new Exception("message isn't stored");
            }

        }catch(Exception err){
            Helper.sendRetryMessage(outStream, chat_id);
            System.out.println("textMessage: " + err.getMessage());
        }   
    } 

    protected void textMessageHelper(int sender_id, int table_id, int group_id, int receiver_id, boolean group, String message, Socket sock, Connection conn){
        try{
            Map<String, Object> receiverUser = Helper.aliveMessage(sock, receiver_id, connectedUsers);

            if(receiverUser != null){
                boolean isAlive = (boolean) receiverUser.get("isAlive");
                if(isAlive){
                    OutputStream receiverOut = (OutputStream) receiverUser.get("out");
                    sendTextMessage(sender_id, table_id, group_id, receiver_id, group, message, receiverOut);
                }else {
                    throw new Exception("user isn't alive");
                }
            }else{
                throw new Exception("receiveruser is null");
            }

        }catch(Exception err){
            
            String receiverToken = Helper.getReceiverToken(receiver_id, conn);

            // store the message into firebase
            Map<String, String> data = new HashMap<>(){{
                put("sender_id", String.valueOf(sender_id));
                put("table_id", String.valueOf(table_id));
                put("group_id", String.valueOf(group_id));
                put("receiver_id", String.valueOf(receiver_id));
                put("group", String.valueOf(group ? ChatType.GROUP.getCode() : ChatType.SINGLE.getCode()));
                put("message", message);
                put("msg_type", "text");
            }};

            Helper.sendDataViaFirebase(data, receiverToken);

            System.out.println("textMessageHelper: " + err.getMessage());
        }
    }

    protected void sendTextMessage(int sender_id, int table_id, int group_id, int receiver_id, boolean group, String message, OutputStream outStream) throws Exception{

        Worker.getPool().getIdleThread().execute(() ->{
            try{
                outStream.write(ChatType.TEXT_MESSAGE.getCode());
                Helper.sendInto32Bit(outStream, sender_id);
                Helper.sendInto32Bit(outStream, table_id);
                Helper.sendInto32Bit(outStream, group_id);
                Helper.sendInto32Bit(outStream, receiver_id);
                
                if(group){
                    outStream.write(ChatType.GROUP.getCode());
                }else{
                    outStream.write(ChatType.SINGLE.getCode());
                }

                byte[] messageBytes = message.getBytes();
                
                Helper.sendInto32Bit(outStream, messageBytes.length);
                outStream.write(messageBytes);

                outStream.flush();
            }catch(Exception err){
                System.out.println("sendTextMessage bgTHread: " + err.getMessage());
            }
        });

    }
}
