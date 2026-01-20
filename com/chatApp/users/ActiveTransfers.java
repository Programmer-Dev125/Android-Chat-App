package com.chatApp.users;

import java.util.concurrent.Future;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;

public class ActiveTransfers {
    private volatile List<Map<String, Object>> activeTransfers = new ArrayList<>();

    synchronized public void addThread(int chat_id, Future<?> thread){

        int index = getIndex(chat_id);

        if(index == -1){
            Map<String, Object> map = new HashMap<>();
            map.put("id", chat_id);
            map.put("thread", thread);

            activeTransfers.add(map);
        }

    }

    synchronized public void removeThread(int chat_id){
        int index = getIndex(chat_id);
        if(index >= 0){
            activeTransfers.remove(index);
        }
    }

    synchronized public void clearAll(){
        activeTransfers.clear();
    }
    
    synchronized public Future<?> getThread(int chat_id){
        int index = getIndex(chat_id);
        if(index >= 0){
            return (Future<?>) activeTransfers.get(index).get("thread");
        }
        return null;
    }

    synchronized public int getIndex(int chat_id){
        int x = -1;
        for(int i = 0; i < activeTransfers.size(); i++){
            int id = (int) activeTransfers.get(i).get("id");
            if(id == chat_id){
                return i;
            }
        }
        return x;
    }
}
