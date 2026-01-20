package com.chatApp.fetch;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.chatApp.enums.ChatType;

import com.chatApp.helper.Helper;

class Users {
    protected void fetchAllUsers(int id, OutputStream outStream, Connection conn){
        try{
            int totalRows = 0;
            ResultSet countQuery = conn.createStatement().executeQuery("SELECT COUNT(*) FROM users");
            while(countQuery.next()){
                totalRows = countQuery.getInt(1);
            }
            totalRows = totalRows - 1;

            if(totalRows > 0){
                
                outStream.write(ChatType.FETCH_ALL_USERS.getCode());
                Helper.sendInto32Bit(outStream, totalRows);

                PreparedStatement selUserStmt = conn.prepareStatement("SELECT * FROM users WHERE id <> ?");
                selUserStmt.setInt(1, id);

                ResultSet selUserResult = selUserStmt.executeQuery();
                while(selUserResult.next()){
                    // meta data
                    Helper.sendInto32Bit(outStream, selUserResult.getInt("id"));
                    Helper.sendInto32Bit(outStream, selUserResult.getInt("version"));
                    
                    byte[] nameBytes = selUserResult.getBytes("name");
                    Helper.sendInto32Bit(outStream, nameBytes.length);
                    
                    String imageName = selUserResult.getString("image");
                    byte[] imageBytes = Files.readAllBytes(new File(imageName).toPath());
                    
                    Helper.sendInto32Bit(outStream, imageBytes.length);

                    outStream.write(nameBytes);
                    outStream.write(imageBytes);

                    System.out.println(imageName);
                }
                outStream.flush();
            }else{
                outStream.write(ChatType.NO_USERS.getCode());
                outStream.flush();
            }

        }catch(Exception err){
            System.out.println("fetchAllUsers: " + err.getMessage());
        }
    }

    protected void fetchUpdatedUsers(int userId, InputStream inStream, OutputStream outStream, Connection conn){
        try{
            System.out.println("updated id: " + userId);
            int totalRows = Helper.format32IntoOne(inStream);
            List<Integer> allIds = new ArrayList<>();
            List<Map<String, Object>> readerList = new ArrayList<>();

            for(int i = 0; i < totalRows; i++){
                Map<String, Object> map = new HashMap<>();
                int id = Helper.format32IntoOne(inStream);
                allIds.add(id);
                map.put("id", id);
                map.put("version", Helper.format32IntoOne(inStream));
                readerList.add(map);
            }
            System.out.println("prevUser: " + readerList);
            
            StringBuilder queryStringBuilder = new StringBuilder("SELECT * FROM users WHERE id IN (");
            int length = readerList.size() - 1;
            
            for(int x = 0; x <= length; x++){
                queryStringBuilder.append(readerList.get(x).get("id"));
                if(x != length) queryStringBuilder.append(","); 
            }
            
            queryStringBuilder.append(")");

            String queryString = new String(queryStringBuilder);
            
            Statement stmt = conn.createStatement();
            ResultSet stmtSet = stmt.executeQuery(queryString);
            
            List<Map<String, Object>> updatedList = new ArrayList<>();
            while(stmtSet.next()){
                int id = (int) stmtSet.getInt("id");
                for(Map<String, Object> map: readerList){
                    int readerId = (int) map.get("id");
                    if(readerId == id){
                        int version = (int) stmtSet.getInt("version");
                        int readerVersion = (int) map.get("version");
                        if(version > readerVersion){
                            
                            Map<String, Object> addMap = new HashMap<>();

                            addMap.put("id", id);
                            addMap.put("version", version);
                            addMap.put("image", stmtSet.getString("image"));
                            
                            updatedList.add(addMap);
                        }
                    }
                }
            }
            System.out.println(updatedList);

            if(!updatedList.isEmpty()){
                    System.out.println("updating users");
                    outStream.write(ChatType.FETCH_UPDATED_USERS.getCode());
                    Helper.sendInto32Bit(outStream, updatedList.size());

                    for(Map<String, Object> map: updatedList){
                        int id = (int) map.get("id");
                        int version = (int) map.get("version");
                        byte[] imageBytes = Files.readAllBytes(new File((String) map.get("image")).toPath());

                        // metadata
                        Helper.sendInto32Bit(outStream, id);
                        Helper.sendInto32Bit(outStream, version);
                        Helper.sendInto32Bit(outStream, imageBytes.length);

                        // data
                        outStream.write(imageBytes);
                        System.out.println("id: " + id + " version: " + version);
                    }
                    outStream.flush();
            }

            fetchNewUsers(userId, inStream, outStream, conn, allIds);
        }catch(Exception err){
            System.out.println("fetchUpdatedUsers: " + err.getMessage());  
        }
        return;
    }
    protected void fetchNewUsers(int userId, InputStream inStream, OutputStream outStream, Connection conn, List<Integer> allIds){
        try{
           
           List<Map<String, Object>> newUsers = new ArrayList<>();

           StringBuilder queryStringBuilder = new StringBuilder("SELECT * FROM users WHERE id NOT IN (");
           queryStringBuilder.append(userId);
           if(allIds.size() > 0){
            queryStringBuilder.append(",");
           }
           
           int length = allIds.size() - 1;
           for(int i = 0; i <= length; i++){
             queryStringBuilder.append(allIds.get(i));
             if(i != length) queryStringBuilder.append(",");
           } 
           queryStringBuilder.append(")");
           System.out.println(queryStringBuilder);

           String queryString = new String(queryStringBuilder);

           Statement stmt = conn.createStatement();
           ResultSet stmtSet = stmt.executeQuery(queryString);

           while(stmtSet.next()){
                Map<String, Object> map = new HashMap<>();

                map.put("id", stmtSet.getInt("id"));
                map.put("version", stmtSet.getInt("version"));
                map.put("name", stmtSet.getString("name"));
                map.put("image", stmtSet.getString("image"));

                newUsers.add(map);
           }

           if(!newUsers.isEmpty()){
                outStream.write(ChatType.FETCH_NEW_USERS.getCode());
                Helper.sendInto32Bit(outStream, newUsers.size());

                for(Map<String, Object> map: newUsers){
                    int id = (int) map.get("id");
                    int version = (int) map.get("version");
                    byte[] nameBytes = ((String) map.get("name")).getBytes();
                    String imageName = (String) map.get("image");
                    byte[] imageBytes = Files.readAllBytes(new File(imageName).toPath());

                    // meta data
                    Helper.sendInto32Bit(outStream, id);
                    Helper.sendInto32Bit(outStream, version);

                    Helper.sendInto32Bit(outStream, nameBytes.length);                    
                    Helper.sendInto32Bit(outStream, imageBytes.length);
                    
                    // data
                    outStream.write(nameBytes);
                    outStream.write(imageBytes);
                }
                outStream.flush();
           }
           
           outStream.write(ChatType.NO_USERS.getCode());
           outStream.flush();

        }catch(Exception err){
            System.out.println("fetchNewUsers: " + err.getMessage());
        }
        return;
    }
}
