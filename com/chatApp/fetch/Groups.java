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

class Groups {
    protected void fetchGroups(InputStream inStream, OutputStream outStream, Connection conn, int id){
        List<Integer> group_ids = new ArrayList<>();

        try{
            
            int groupLen = Helper.format32IntoOne(inStream);
            int[] allIds = new int[groupLen];

            for(int x = 0; x < allIds.length; x++){
                allIds[x] = Helper.format32IntoOne(inStream);
            }

            StringBuilder strBuilder = new StringBuilder("SELECT group_id FROM group_members WHERE group_id NOT IN (");

            for(int x = 0; x < allIds.length; x++){
                strBuilder.append(allIds[x]);
                if(x != (allIds.length - 1)){
                    strBuilder.append(",");
                }else{
                    strBuilder.append(") AND user_id=" + id);
                }
            }            
            
            String str = new String(strBuilder);

            Statement groupStmt = conn.createStatement();
            ResultSet set = groupStmt.executeQuery(str);
        
            while(set.next()){
                group_ids.add(set.getInt(1));
            }

            sendGroups(outStream, group_ids, conn, id);

        }catch(Exception err){
            System.out.println("fetchGroups: " + err.getClass().getName()  + " " + err.getMessage());
        }
    }
    
    protected void fetchGroupsOnLogin(OutputStream outStream, InputStream inStream, Connection conn){
        List<Integer> group_ids = new ArrayList<>();
        try{
            
            int user_id = Helper.format32IntoOne(inStream);
            PreparedStatement stmt = conn.prepareStatement("SELECT group_id FROM group_members WHERE user_id=?");
            stmt.setInt(1, user_id);

            ResultSet res = stmt.executeQuery();

            while(res.next()){
                int group_id = res.getInt(1);
                group_ids.add(group_id);
            }

            sendGroups(outStream, group_ids, conn, user_id);
        }catch(Exception err){
            System.out.println("fetchGroupsOnLogin: " + err.getMessage());
        }
    }

    protected void sendGroups(OutputStream outStream, List<Integer> group_ids, Connection conn, int myId){
        List<Map<String, Object>> lists = new ArrayList<>();
        try{
            if(!group_ids.isEmpty()){
                for(int groupId: group_ids){
                    PreparedStatement stmt = conn.prepareStatement("SELECT * FROM group_table WHERE id=?");
                    stmt.setInt(1, groupId);

                    ResultSet stmtSet = stmt.executeQuery();
                    while(stmtSet.next()){
                        Map<String, Object> map  = new HashMap<>();

                        int fetchId = stmtSet.getInt(1);
                        byte[] fetchName = stmtSet.getBytes(2);
                        byte[] fetchImage = Files.readAllBytes(new File(stmtSet.getString(3)).toPath());

                        PreparedStatement prStmt = conn.prepareStatement("SELECT user_id FROM group_members WHERE group_id=?");

                        prStmt.setInt(1, fetchId);

                        ResultSet prStmtSet = prStmt.executeQuery();
                        List<Integer> userIds = new ArrayList<>();
                        
                        while(prStmtSet.next()){
                            userIds.add(prStmtSet.getInt(1));
                        }

                        map.put("id", fetchId);
                        map.put("name", fetchName);
                        map.put("image", fetchImage);
                        map.put("userIds", userIds);

                        lists.add(map);
                    }   
                }
            }

            if(!lists.isEmpty()){
                for(Map<String, Object> map: lists){
                    int group_id = (int) map.get("id");
                    byte[] name = (byte[]) map.get("name");
                    byte[] imageBytes = (byte[]) map.get("image");
                    List<Integer> user_ids = (List<Integer>) map.get("userIds");

                    outStream.write(ChatType.SUCCESS.getCode());
                    outStream.write(ChatType.GROUP.getCode());
                    Helper.sendInto32Bit(outStream, group_id);
                    Helper.sendInto32Bit(outStream, user_ids.size());

                    for(int xId: user_ids){
                        Helper.sendInto32Bit(outStream, xId);
                    }

                    Helper.sendInto32Bit(outStream, name.length);
                    outStream.write(name);

                    Helper.sendInto32Bit(outStream, imageBytes.length);
                    outStream.write(imageBytes);
                    outStream.flush();
                 }
            }
            
            outStream.write(ChatType.NO_NEW_GROUPS.getCode());
            outStream.flush();
        }catch(Exception err){
            System.out.println("sendGroups: " + err.getMessage());
        }
    }
}
