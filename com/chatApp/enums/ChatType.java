package com.chatApp.enums;

public enum ChatType {
    
    LOGIN(1),
    FETCHCHAT(3),
    CHATSEEN(5),
    FETCHINGSTATUS(6),
    STORINGSTATUS(7),
    STATUSVIEWER(8),
    CREATEGROUP(9),
    FETCHGROUP(10),
    FETCHGROUPSONLOGIN(11),
    NO_NEW_GROUPS(12),
    TOKEN(13),
    PING(59),
    PINGWITHUSER(69),
    SINGLE(33),
    GROUP(34),
    ARE_ALIVE(79),
    IS_ALIVE(89),
    CLOSE(99),
    TEXT_MESSAGE(101),
    FILE_MESSAGE(102),
    IMAGE_MESSAGE(103),
    SEND_FULL_FILE(104),
    STOP_FILE(105),
    LAST_PACKET(106),
    PACKET(107),
    FAILURE(71),
    SUCCESS(65),
    MESSAGE_RECEIVED(97),
    MESSAGE_NOT_RECEIVED(98),
    SEND_IMAGE(95),
    DONT_SEND_IMAGE(96), 
    FETCH_ALL_USERS(90),
    FETCH_UPDATED_USERS(91),
    FETCH_NEW_USERS(92),
    NO_USERS(93);

    
    private final int code;

    ChatType(int code){
        this.code = code;
    }
    
    public byte getCode(){
        return (byte) code;
    }

    public static ChatType getChatCode(int code){
        for(ChatType type: values()){
            if(type.code == code) return type;
        }
        return null;
    }

}
