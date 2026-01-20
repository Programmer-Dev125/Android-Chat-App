package com.chatApp.post;

import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;

import com.chatApp.helper.Helper;

public final class Post {

    private final Text text = new Text();
    private final Image image = new Image();
    private final FileMessage flMessage = new FileMessage();

    public void textMessage(InputStream inStream, OutputStream outStream, Connection conn){
        text.textMessage(inStream, outStream, conn);
    }

    // public void sendTextMessage(int sender_id, int table_id, int group_id, int receiver_id, boolean group, String message, OutputStream outStream) throws Exception{
    //     text.sendTextMessage(sender_id, table_id, group_id, receiver_id, group, message, outStream);
    // }

    public void imageMessage(InputStream inStream, OutputStream outStream, Connection conn){
        image.imageMessage(inStream, outStream, conn);
    }
    
    // public void sendImageMessage(int sender_id, int table_id, int group_id, int receiver_id, boolean group, byte[] imageBytes, OutputStream outStream) throws Exception{
    //     image.sendImageMessage(sender_id, table_id, group_id, receiver_id, group, imageBytes, outStream);
    // }

    public void fileMessage(InputStream  inStream, OutputStream outStream, Connection conn){
        flMessage.fileMessage(inStream, outStream, conn);
    }

    // public void sendFileMessage(int sender_id, int table_id, int group_id, int receiver_id, boolean group, byte[] file_name, byte[] file_type, byte[] file_bytes, OutputStream outStream) throws Exception{

    //     flMessage.sendFileMessage(sender_id, table_id, group_id, receiver_id, group, file_name, file_type, file_bytes, outStream);
    // }
    public void storeToken(int id, InputStream inStream, Connection conn){
        try{
            
            int tokenLen = Helper.format32IntoOne(inStream);
            String token = new String(inStream.readNBytes(tokenLen));

            PreparedStatement stmt = conn.prepareStatement("UPDATE users SET token=? WHERE id=?");
            stmt.setString(1, token);
            stmt.setInt(2, id);

            int updated = stmt.executeUpdate();

            if(updated == 1){
                System.out.println("token updated");
            }else{
                System.out.println("token isn't updated");
            }

        }catch(Exception err){
            System.out.println("storeToken: " + err.getClass().getName() + " " + err.getMessage());
        } 
    }
}
