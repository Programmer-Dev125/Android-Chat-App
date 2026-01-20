package com.chatApp.helper;

import java.net.Socket;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.AndroidConfig;

import com.chatApp.enums.ChatType;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import com.chatApp.post.Post;
import com.chatApp.users.ConnectedUsers;


public final class Helper {
    
    public static boolean createFile(String path, byte[] imageBytes){
        FileOutputStream flOut = null;
        boolean created = false;
        File fl = null;
        try{
            fl = new File(path);
            flOut = new FileOutputStream(fl);
            flOut.write(imageBytes);
        }catch(Exception err){
            System.out.println("createFile: " + err.getMessage());
        } finally{
            if(flOut != null) try{flOut.close();}catch(Exception e){}
            if(fl != null) if(fl.exists()) created = true; 
        }
        return created;
    }

    public static void sendInto32Bit(OutputStream outStream, int len){
        try{
            outStream.write((len >> 24) & 0xFF);
            outStream.write((len >> 16) & 0xFF);
            outStream.write((len >> 8) & 0xFF);
            outStream.write((len >> 0) & 0xFF);
        }catch(Exception err){
            System.out.println("extract: " + err.getMessage()); 
        }
    }

    public static int format32IntoOne(InputStream inStream){
        int len = 0;
         
         try{
           
            int firstByte = inStream.read() & 0xFF;
            int secondByte = inStream.read() & 0xFF;
            int thirdByte = inStream.read() & 0xFF;
            int lastByte = inStream.read() & 0xFF;

            len = (firstByte << 24) | (secondByte << 16) | (thirdByte << 8) | lastByte;
         
         }catch(Exception err){
            System.out.println("deExtract: " + err.getMessage());
         }
         
         return len;
    }

    public static void checkUser(Socket socket, InputStream inStream, OutputStream outStream, boolean isUser, ConnectedUsers connectedUsers, Connection conn, Post post){
        try{
            if(isUser){
                
                int id = Helper.format32IntoOne(inStream);

                connectedUsers.addConnectedUser(id, socket);
                System.out.println(connectedUsers.getConnectedUsers());
                
                // try{
                //     Map<String, Object> user = connectedUsers.hasUserInList(id);

                //     if(user != null && user.containsKey("socket") && user.containsKey("id")){
                //         Worker.getPool().getIdleThread().execute(() ->{
                //             try{
                //                 List<Map<String, Object>> allChats = new ArrayList<>();
                //                 List<Integer> chat_ids = new ArrayList<>();

                //                 PreparedStatement stmt = conn.prepareStatement("SELECT chat_id FROM chat_cache WHERE user_id=?");
                //                 stmt.setInt(1, id);

                //                 ResultSet query = stmt.executeQuery();

                //                 while(query.next()){
                //                     chat_ids.add(query.getInt("chat_id"));
                //                 }

                //                 if(chat_ids.isEmpty()){
                //                     System.out.println("No message in chat_cache");
                //                 }else{
                //                     for(int chat_id : chat_ids){
                //                         PreparedStatement prStmt = conn.prepareStatement("SELECT * FROM chats WHERE id=?");
                //                         prStmt.setInt(1, chat_id);

                //                         ResultSet resultQuery = prStmt.executeQuery();

                //                         while(resultQuery.next()){
                //                             Map<String, Object> map = new HashMap<>();
                                            
                //                             map.put("id", resultQuery.getInt("id"));
                //                             map.put("sender_id", resultQuery.getInt("sender_id"));
                //                             map.put("group_id", resultQuery.getInt("group_id"));
                //                             map.put("receiver_id", resultQuery.getInt("receiver_id"));
                //                             map.put("file_type", resultQuery.getBytes("file_type"));
                //                             map.put("file_name", resultQuery.getBytes("file_name"));
                //                             map.put("message_type", resultQuery.getString("message_type"));
                //                             map.put("content", resultQuery.getString("content"));
                //                             map.put("is_group", resultQuery.getInt("is_group"));

                //                             allChats.add(map);
                //                         }
                //                     }
                //                 }

                //                 if(allChats.isEmpty()){
                //                     System.out.println("Chats are empty");
                //                 }else{
                //                     for(Map<String, Object> map: allChats){
                                        
                //                         int table_id = (int) map.get("id");
                //                         int sender_id = (int) map.get("sender_id");
                //                         int group_id = (int) map.get("group_id");
                //                         int receiver_id = (int) map.get("receiver_id");
                //                         int is_group = (int) map.get("is_group");
                //                         byte[] file_type = (byte[]) map.get("file_type");
                //                         byte[] file_name = (byte[]) map.get("file_name");
                //                         String message_type = (String) map.get("message_type");
                //                         String content = (String) map.get("content");
                                        
                //                         boolean group = is_group == 1;

                //                         switch(message_type){
                //                             case "text":
                //                             {
                //                                 post.sendTextMessage(sender_id, table_id, group_id, receiver_id, group, content, outStream);
                //                             };
                //                                 break;
                //                             case "image":
                //                             {
                //                                 byte[] imageBytes = Files.readAllBytes(new File(content).toPath());
                //                                 post.sendImageMessage(sender_id, table_id, group_id, receiver_id, group, imageBytes, outStream);
                //                             };
                //                                 break;
                //                             case "file":
                //                             {
                //                                 byte[] file_bytes = Files.readAllBytes(new File(content).toPath());
                                                
                //                                 post.sendFileMessage(sender_id, table_id, group_id, receiver_id, group, file_name, file_type, file_bytes, outStream);
                //                             };
                //                                 break;
                //                             default:
                //                                 System.out.println("default message handler");
                //                                 break;

                //                         }

                //                     }
                //                 }
                //             }catch(Exception err){
                //                 System.out.println("checkUser bgThread Submit: " + err.getClass().getName() + " " + err.getMessage());
                //             }
                //         });

                //     }                    
                // }catch(Exception err){
                //     System.out.println("failed to fetch chat");
                // }

            }else{
                connectedUsers.addConnectedUser(0, socket);
                System.out.println(connectedUsers.getConnectedUsers()); 
            }
            
        }catch(Exception err){
            System.out.println("Inside CheckUser: " + err.getMessage());
        }
        
        return;
     }
     
     public static void sendConfirmation(OutputStream outStream, int chat_id, String message_type, String main_path){    
        try{
            // Send client confirmation that their message is sent
            outStream.write(ChatType.MESSAGE_RECEIVED.getCode());
            Helper.sendInto32Bit(outStream, chat_id);
            if(message_type.equals("image") || message_type.equals("file")){
                
                outStream.write(ChatType.FILE_MESSAGE.getCode());
                byte[] path_bytes = main_path.getBytes();
                Helper.sendInto32Bit(outStream, path_bytes.length);
                outStream.write(path_bytes);
                int file_len = (int) new File(main_path).length();
                Helper.sendInto32Bit(outStream, file_len);

            }else if(message_type.equals("text")){
                outStream.write(ChatType.TEXT_MESSAGE.getCode());
            }
            outStream.flush();
        }catch(Exception err){
            System.out.println("sendConfirmation: " + err.getMessage());    
        }
     }

     public static void sendRetryMessage(OutputStream outStream, int chat_id){
         try{
             outStream.write(ChatType.MESSAGE_NOT_RECEIVED.getCode());
             Helper.sendInto32Bit(outStream, chat_id);
             outStream.flush();               
        }catch(Exception err){
             System.out.println("sendRetryMessage: " + err.getMessage()); 
        }
     }

     public static Map<String, Object> storeMessageIntoChat(Map<String, Object> map, Connection conn){
        
        Map<String, Object> chatInfo = new HashMap<>();

        chatInfo.put("inserted", false);

        int sender_id = (int) map.get("sender_id");
        int group_id = (int) map.get("group_id");
        int receiver_id = (int) map.get("receiver_id");
        String file_type = (String) map.get("file_type");
        String file_name = (String) map.get("file_name");
        String sub_path = (String) map.get("sub_path");
        String main_path = (String) map.get("main_path");
        int file_offset = (int) map.get("file_offset");
        int file_delivered = (int) map.get("file_delivered");
        int is_group = (int) map.get("is_group");
        String message_type = (String) map.get("message_type");
        String content = (String) map.get("content");


        try{
            
            PreparedStatement stmt = conn.prepareStatement("INSERT INTO chats (sender_id, group_id, receiver_id, file_type, file_name, sub_path, main_path, file_offset, file_delivered, is_group, message_type, content) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);

            stmt.setInt(1, sender_id);
            stmt.setInt(2, group_id);
            stmt.setInt(3, receiver_id);
            stmt.setString(4, file_type);
            stmt.setString(5, file_name);
            stmt.setString(6, sub_path);
            stmt.setString(7, main_path);
            stmt.setInt(8, file_offset);
            stmt.setInt(9, file_delivered);
            stmt.setInt(10, is_group);
            stmt.setString(11, message_type);
            stmt.setString(12, content);

            int inserted = stmt.executeUpdate();

            if(inserted == 1){
                ResultSet keys = stmt.getGeneratedKeys();
                if(keys.next()){
                    chatInfo.put("inserted", true);
                    chatInfo.put("table_id", keys.getInt(1));
                }
            }else{
                System.out.println("chat not inserted");
            }

        }catch(Exception err){
            System.out.println("storeMessageIntoChat: " + err.getMessage());
        }


        return chatInfo;  
     }
     public static Map<String, Object> aliveMessage(Socket receiverSocket, int receiver_id, ConnectedUsers connectedUsers) throws Exception{

        Map<String, Object> map = new HashMap<>();
        map.put("isAlive", false);

        Map<String, Object> receiverUser = connectedUsers.hasUserInList(receiver_id);

        if(receiverUser != null && receiverUser.containsKey("socket")){

            receiverSocket = (Socket) receiverUser.get("socket");

            receiverSocket.setSoTimeout(5000);
            OutputStream receiverOut = (OutputStream) receiverSocket.getOutputStream();
            receiverOut.write(ChatType.ARE_ALIVE.getCode());
            receiverOut.flush();

            CountDownLatch latch = new CountDownLatch(1);
            connectedUsers.setLock(receiver_id, latch);

            latch.await(6, TimeUnit.SECONDS);

            Map<String, Object> updatedUser = connectedUsers.hasUserInList(receiver_id);

            if(updatedUser != null && (boolean) updatedUser.get("isAlive")){
                Socket socket = (Socket) updatedUser.get("socket");
                OutputStream updatedOut = socket.getOutputStream();
                map.put("isAlive", true);
                map.put("out", updatedOut);
                connectedUsers.setAliveState(socket, false);
            }else{
                Socket newSocket = (Socket) updatedUser.get("socket");
                connectedUsers.deleteFromId(receiver_id, newSocket);
            }
        }

        return map;
    }

    public static void deleteChat(int chat_id, Connection conn){
        boolean hasChatNotSend = false;
        try{

            PreparedStatement stmt = conn.prepareStatement("SELECT * FROM chat_cache WHERE chat_id=? LIMIT 1");
            stmt.setInt(1, chat_id);
            ResultSet result = stmt.executeQuery();
            
            hasChatNotSend = false;
            
            if(result.next()){
                hasChatNotSend = true;
            }

            if(hasChatNotSend){
                System.out.println("chat_cache have the chat for a given user and id");
                return;
            }
        }catch(Exception e){
            System.out.println("first: " + e.getClass().getName() + " " + e.getMessage());
        }

        try{

            PreparedStatement checkFileImage = conn.prepareStatement("SELECT content, message_type FROM chats WHERE id=?");
            checkFileImage.setInt(1, chat_id);

            ResultSet set = checkFileImage.executeQuery();
            while(set.next()){
                String message_type = set.getString("message_type");
                String content = set.getString("content");

                if(message_type.equals("file") || message_type.equals("image")){
                    try{
                        new File(content).delete();
                    }catch(Exception err){
                        System.out.println("file not deleted" + err.getMessage());
                    }
                }
            }


            PreparedStatement newStmt = conn.prepareStatement("DELETE FROM chats WHERE id=?");
            newStmt.setInt(1, chat_id);

            int deleted = newStmt.executeUpdate();
            if(deleted == 1){
                System.out.println("chat is deleted");
            }else{
                System.out.println("chat is not deleted");
            }

        }catch(Exception err){
            System.out.println("deleteChat: " + err.getMessage());
        }
    
    }

    public static boolean storeChatCache(int user_id, int chat_id, Connection conn){
        boolean storedChat = false;
        try{
            PreparedStatement stmt = conn.prepareStatement("INSERT INTO chat_cache (user_id, chat_id) VALUES (?, ?)");
            
            stmt.setInt(1, user_id);
            stmt.setInt(2, chat_id);

            int inserted = stmt.executeUpdate();
           
            if(inserted == 1){
                storedChat = true;
                System.out.println("chat_cache is populated");
            }else{
                System.out.println("chat_cache isn't populated");
            }

        }catch(Exception err){
            System.out.println("storeChatCache: " + err.getMessage());
        }
        
        return storedChat;
    }

    public static boolean deleteChatCache(int user_id, int chat_id, Connection conn){
        boolean isDeleted = false;
        try{
            
            PreparedStatement stmt = conn.prepareStatement("DELETE FROM chat_cache WHERE user_id=? AND chat_id=?");
            stmt.setInt(1, user_id);
            stmt.setInt(2, chat_id);

            int deleted = stmt.executeUpdate();
            
            if(deleted == 1){
                isDeleted = true;
                System.out.println("chat_cahce is deleted");
            }else{
                System.out.println("chat_cache is not deleted");
            }

        }catch(Exception err){
            System.out.println("deleteChatCache: " + err.getMessage());
        }
        return isDeleted;
    }

    public static List<Integer> getGroupUsers(int user_id, int group_id, Connection conn){
        List<Integer> users = new ArrayList<>();
        try{
            PreparedStatement stmt = conn.prepareStatement("SELECT user_id FROM group_members WHERE group_id=? AND user_id <> ?");
            
            stmt.setInt(1, group_id);
            stmt.setInt(2, user_id);

            ResultSet result = stmt.executeQuery();

            while(result.next()){
                users.add(result.getInt(1));
            }

        }catch(Exception err){
            System.out.println("getGroupUsers: " + err.getMessage());
        }
        return users;
    }

    public static String createThumbnailImage(byte[] imageBytes, int width, int height, String path){
        
        String thumbnail_path = "";        

        try{
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
            Image img = image.getScaledInstance(width, height, Image.SCALE_SMOOTH);
            BufferedImage resizedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);


            Graphics2D gd = resizedImage.createGraphics();
            gd.drawImage(img, 0, 0, null);
            gd.dispose();

            ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
            ImageIO.write(resizedImage, "jpg", byteOut);
            
            ImageWriter jpgWriter = ImageIO.getImageWritersByFormatName("jpg").next();
            ImageWriteParam jpgWriteParam = jpgWriter.getDefaultWriteParam();
            jpgWriteParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            jpgWriteParam.setCompressionQuality(0.3f);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageOutputStream ios = ImageIO.createImageOutputStream(baos);

            // Compress even further
            jpgWriter.setOutput(ios);
            jpgWriter.write(null, new javax.imageio.IIOImage(resizedImage, null, null), jpgWriteParam);
            jpgWriter.dispose();
            byte[] thumbnail_bytes = baos.toByteArray();
            File fl = new File(path);
            Files.write(fl.toPath(), thumbnail_bytes, StandardOpenOption.CREATE_NEW);
            thumbnail_path = fl.getPath();

        }catch(Exception err){
            System.out.println("");
        }
        return thumbnail_path;
    }

    public static String getReceiverToken(int id, Connection conn){
        String token = "";
        try{
            
            PreparedStatement stmt = conn.prepareStatement("SELECT token FROM users WHERE id=?");
            stmt.setInt(1, id);

            ResultSet result = stmt.executeQuery();

            if(result.next()){
                token = result.getString("token");
            }

        }catch(Exception err){
            System.out.println("fetchToken: " + err.getClass().getName() + " " + err.getMessage());
        }
        
        return token;
    }
    public static void sendDataViaFirebase(Map<String, String> data, String token){
        try{
            AndroidConfig config = AndroidConfig.builder().setPriority(AndroidConfig.Priority.HIGH).build();

            Message fcmMessage = Message.builder().setToken(token).setAndroidConfig(config).putAllData(data).build();

            String messageSent = FirebaseMessaging.getInstance().send(fcmMessage);

            System.out.println("Message sent: " + messageSent);

        }catch(Exception err){
            System.out.println("sendDataViaFirebase: " + err.getClass().getName() + " " + err.getMessage());
        }
    }
}
