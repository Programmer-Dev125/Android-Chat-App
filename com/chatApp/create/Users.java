package com.chatApp.create;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import com.chatApp.enums.ChatType;

import com.chatApp.helper.Helper;

class Users {
    
    protected void createUser(Socket socket, InputStream inStream, Connection conn, OutputStream outStream){
        try{ 
             
            ChatType type = ChatType.getChatCode(inStream.read());
            int nameLen = Helper.format32IntoOne(inStream);
            String name = new String(inStream.readNBytes(nameLen), "utf-8");

            PreparedStatement  stmt = conn.prepareStatement("SELECT * FROM users WHERE name=?");
            stmt.setString(1, name);

            ResultSet set = stmt.executeQuery();

            // User before credentials
            boolean userExists = false;
            int id = 0;
            int version = 0;
            String imageName = "";
            
            while(set.next()){
                System.out.println("user exists");
                userExists = true;
                id = set.getInt("id");
                version = set.getInt("version");
                imageName = set.getString("image");
            }

            
            if(type == ChatType.DONT_SEND_IMAGE){
                
                if(userExists){
                    outStream.write(ChatType.SUCCESS.getCode());
                    outStream.write(ChatType.SINGLE.getCode());
                    Helper.sendInto32Bit(outStream, id);

                    File fl = new File(imageName);
                    if(fl.exists()){
                        System.out.println("file exists");
                        outStream.write(ChatType.SEND_IMAGE.getCode());
                        byte[] imageBytes = Files.readAllBytes(fl.toPath());
                        Helper.sendInto32Bit(outStream, imageBytes.length);
                        outStream.write(imageBytes);
                    }
                    
                }else{ 
                    byte[] imageReq = "Image is required for first time login".getBytes();
                    outStream.write(ChatType.FAILURE.getCode());
                    Helper.sendInto32Bit(outStream, imageReq.length);
                    outStream.write(imageReq);
                }

            }else if(type == ChatType.SEND_IMAGE){
                
                int imageLen = Helper.format32IntoOne(inStream);
                byte[] imageBytes = inStream.readNBytes(imageLen);

                String path = "media/images/" + name.toLowerCase() + ".png";
                Helper.createFile(path, imageBytes);

                if(userExists){

                    PreparedStatement prStmt = conn.prepareStatement("UPDATE users SET version=? WHERE name=?");
                    prStmt.setInt(1, ++version);
                    prStmt.setString(2, name);

                    int inserted = prStmt.executeUpdate();
                    
                    if(inserted == 1){

                        outStream.write(ChatType .SUCCESS.getCode());
                        outStream.write(ChatType.SINGLE.getCode());
                        Helper.sendInto32Bit(outStream, id);
                        outStream.write(ChatType.DONT_SEND_IMAGE.getCode());
                    }else{
                        byte[] failtoSign = "Fail to update the user version, please try again".getBytes();
                        outStream.write(ChatType.FAILURE.getCode());
                        Helper.sendInto32Bit(outStream, failtoSign.length);
                        outStream.write(failtoSign);
                    }

                }else{
                    PreparedStatement insertPrSt = conn.prepareStatement("INSERT INTO users (name, image, version) VALUES (?, ?, ?)");

                    insertPrSt.setString(1, name);
                    insertPrSt.setString(2, path);
                    insertPrSt.setInt(3, 1);

                    int executeUpdate = insertPrSt.executeUpdate();

                    if(executeUpdate == 1){
                       
                        PreparedStatement  prStmt = conn.prepareStatement("SELECT * FROM users WHERE name=?");
                        prStmt.setString(1, name);
                        ResultSet prStmtResult = prStmt.executeQuery();

                       int userId = 0;
                       if(prStmtResult.next()){
                          userId = prStmtResult.getInt("id"); 
                       }
                       outStream.write(ChatType.SUCCESS.getCode());
                       outStream.write(ChatType.SINGLE.getCode());
                       Helper.sendInto32Bit(outStream, userId);
                       outStream.write(ChatType.DONT_SEND_IMAGE.getCode());
                
                    }else{
                       byte[] failToInsertUser = "Fail to store user, please try again".getBytes();
                       outStream.write(ChatType.FAILURE.getCode());
                       Helper.sendInto32Bit(outStream, failToInsertUser.length);
                       outStream.write(failToInsertUser);    
                    }
                }

            }
             
            outStream.flush();

        }catch(Exception err){
            System.out.println("Inside Store user: " + err.getMessage());
        }
    }
}
