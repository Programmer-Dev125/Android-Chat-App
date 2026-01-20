package com.chatApp.create;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.sql.Connection;

public final class Create {

    private final Users users = new Users();
    private final Table table = new Table();
    private final Group group = new Group();

    public void createUser(Socket socket, InputStream inStream, Connection conn, OutputStream outStream){
        users.createUser(socket, inStream, conn, outStream);
    }

    public void createTable(String tableName, Connection conn){
        table.createTable(tableName, conn);
    }

    public void createGroup(InputStream inStream, OutputStream outStream, Connection conn, int myId){
        group.createGroup(inStream, outStream, conn, myId);
    }
}
