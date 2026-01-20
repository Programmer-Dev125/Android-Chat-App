package com.chatApp.create;

import java.sql.Statement;
import java.sql.Connection;

class Table {

    protected void createTable(String tableName, Connection conn){
        try{
            Statement stmt = conn.createStatement();
            switch(tableName){
                case "users":
                    stmt.execute("CREATE TABLE users (" +
                     "id INT AUTO_INCREMENT PRIMARY KEY,"+
                     "name VARCHAR(255) NOT NULL,"+
                     "image VARCHAR(255) NOT NULL,"+
                     "version INT NOT NULL,"+
                     "token VARCHAR(255))");
                    break;
                case "chats":
                    stmt.execute("CREATE TABLE chats (" + 
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "sender_id INT NOT NULL," +
                    "group_id INT,"+
                    "receiver_id INT,"+
                    "file_type VARCHAR(255),"+
                    "file_name VARCHAR(255),"+
                    "sub_path VARCHAR(255),"+
                    "main_path VARCHAR(255),"+
                    "file_offset INT,"+
                    "file_delivered BIT DEFAULT 0,"+
                    "is_group BIT DEFAULT 0,"+
                    "message_type VARCHAR(255) NOT NULL,"+
                    "content MEDIUMTEXT,"+
                    "send_at DATETIME DEFAULT CURRENT_TIMESTAMP)");
                    break;
                case "chat_cache":
                    stmt.execute("CREATE TABLE chat_cache ("+
                    "id INT AUTO_INCREMENT PRIMARY KEY,"+
                    "user_id INT NOT NULL,"+
                    "chat_id INT NOT NULL)");
                    break;    
                case "group_table":
                    stmt.execute("CREATE TABLE group_table ("+ 
                    "id INT AUTO_INCREMENT PRIMARY KEY,"+
                    "name VARCHAR(100) NOT NULL,"+
                    "image_path VARCHAR(255) NOT NULL)");
                    break;
                case "group_members":
                    stmt.execute("CREATE TABLE group_members (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY,"+
                    "group_id INT,"+
                    "user_id INT)");
                    break;
                case "status":
                    stmt.execute("CREATE TABLE status (" + 
                    "id INT AUTO_INCREMENT PRIMARY KEY,"+
                    "status_type VARCHAR(255),"+
                    "content_type VARCHAR(100),"+
                    "image_path VARCHAR(255),"+
                    "message VARCHAR(255),"+
                    "bg_color VARCHAR(100),"+
                    "user_id INT)");
                    break;       
            }
            System.out.println(tableName + " created");
        }catch(Exception err){
            System.out.println("createTableInsider: " + err.getMessage());
        }
    }
    
}
