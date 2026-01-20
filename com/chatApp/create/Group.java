package com.chatApp.create;

import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.chatApp.enums.ChatType;

import com.chatApp.helper.Helper;

class Group {
    protected void createGroup(InputStream inStream, OutputStream outStream, Connection conn, int myId){
        try{
            
            int howManyUsers = Helper.format32IntoOne(inStream);
            List<Integer> ids = new ArrayList<>();
            
            for(int x = 0; x < howManyUsers; x++){
                ids.add(Helper.format32IntoOne(inStream));
            }
            
            int nameLen = Helper.format32IntoOne(inStream);
            String group_name = new String(inStream.readNBytes(nameLen), "utf-8");

            int imageLen = Helper.format32IntoOne(inStream);
            byte[] imageBytes = inStream.readNBytes(imageLen);
            
            String path = "media/images/" + group_name + System.currentTimeMillis() + ".png"; 

            Helper.createFile(path, imageBytes);

            PreparedStatement stmt = conn.prepareStatement("INSERT INTO group_table (name, image_path) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS); // is this because of this
            stmt.setString(1, group_name);
            stmt.setString(2, path);

            int hasCreated = stmt.executeUpdate();

            if(hasCreated == 1){
                ResultSet genKeys = stmt.getGeneratedKeys();
                
                int rowId = 0;
                
                if(genKeys.next()){
                    rowId = genKeys.getInt(1);
                }

                outStream.write(ChatType.SUCCESS.getCode());
                outStream.write(ChatType.GROUP.getCode());
                Helper.sendInto32Bit(outStream, rowId);
                Helper.sendInto32Bit(outStream, ids.size());

                for(int sendId: ids){
                    Helper.sendInto32Bit(outStream, sendId);
                }
                
                Helper.sendInto32Bit(outStream, nameLen);
                outStream.write(group_name.getBytes());

                Helper.sendInto32Bit(outStream, imageBytes.length);
                outStream.write(imageBytes);
                outStream.flush();

                final int inRowId = rowId;
                
                ids.add(myId);
                
                PreparedStatement newStmt = conn.prepareStatement("INSERT INTO group_members (group_id, user_id) VALUES (? , ?)");
                        
                for(int userId: ids){
                        
                    newStmt.setInt(1, inRowId);
                    newStmt.setInt(2, userId);

                    int updated = newStmt.executeUpdate();
                    if(updated == 1){
                        System.out.println("group member table inserted");
                    }else{
                        System.out.println("group member table not inserted");
                    }
                }

            }else{
                byte[] messageBytes = "Failed to create group".getBytes();
                outStream.write(ChatType.FAILURE.getCode());
                Helper.sendInto32Bit(outStream, messageBytes.length);
                outStream.write(messageBytes);
                outStream.flush();
            }

        }catch(Exception err){
            System.out.println("createGroup: " + err.getMessage());
        }
    }
}
