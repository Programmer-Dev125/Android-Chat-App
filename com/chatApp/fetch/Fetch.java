package com.chatApp.fetch;

import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.List;

public final class Fetch {

    private final Users users = new Users();
    private final Groups groups = new Groups();

    public void fetchAllUsers(int id, OutputStream outStream, Connection conn){
        users.fetchAllUsers(id, outStream, conn);
    }

    public void fetchUpdatedUsers(int userId, InputStream inStream, OutputStream outStream, Connection conn){
        users.fetchUpdatedUsers(userId, inStream, outStream, conn);
    }
    
    public void fetchNewUsers(int userId, InputStream inStream, OutputStream outStream, Connection conn, List<Integer> allIds){
        users.fetchNewUsers(userId, inStream, outStream, conn, allIds);
    }


    public void fetchGroups(InputStream inStream, OutputStream outStream, Connection conn, int id){
        groups.fetchGroups(inStream, outStream, conn, id);    
    }

    public void fetchGroupsOnLogin(OutputStream outStream, InputStream inStream, Connection conn){
        groups.fetchGroupsOnLogin(outStream, inStream, conn);    
    }

    public void sendGroups(OutputStream outStream, List<Integer> group_ids, Connection conn, int myId){
        groups.sendGroups(outStream, group_ids, conn, myId);
    }
}
