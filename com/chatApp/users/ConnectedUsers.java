package com.chatApp.users;

import java.net.Socket;
import java.net.InetAddress;
import java.util.List;
import java.util.ArrayList;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.HashMap;

public final class ConnectedUsers {

    private final List<Map<String, Object>> users = new ArrayList<>(); 
    
    private static ConnectedUsers connectedUsers = new ConnectedUsers();

    public static ConnectedUsers getUsers(){
        return connectedUsers;
    }

    private ConnectedUsers(){}

    synchronized public void addConnectedUser(int id, Socket socket){
        
        for(Map<String, Object> iterator: users){
            
            Socket sock = (Socket) iterator.get("socket");
            InetSocketAddress sockAddress = (InetSocketAddress) sock.getRemoteSocketAddress();
            InetAddress addr = sockAddress.getAddress();
            
            InetSocketAddress givenSocketAddr = (InetSocketAddress) socket.getRemoteSocketAddress();
            
            // If IP is same - port can be different depending on router 
            if(givenSocketAddr.getAddress().equals(addr)){
               if(id == 0) return;
               
               iterator.put("id", id);
               iterator.put("socket", socket);
               return;
            }

        }

        Map<String, Object> map = new HashMap<>();
        
        map.put("socket", socket);
        map.put("id", id);

        users.add(map);
    }

    synchronized public int getIndex(Socket socket){
        int index = -1;
        for(int x = 0; x < users.size(); x++){

            // Get the IP address of given socket
            InetAddress address =  (InetAddress) ((InetSocketAddress) socket.getRemoteSocketAddress()).getAddress();

            // Get the IP address of socket exists in user
            InetAddress addrInList = (InetAddress) ((InetSocketAddress) ((Socket) users.get(x).get("socket")).getRemoteSocketAddress()).getAddress();

            if(address.equals(addrInList)){
                index = x;
                break;
            }
        }
        return index; 
    }
    
    synchronized public int getId(Socket socket){
        int id = 0;
        int index = getIndex(socket);
        if(index >= 0){
            id = (int) users.get(index).get("id");
        }
        return id;
    }

    synchronized public void removeConnectedUser(int id, Socket socket){
        int position = getIndex(socket);
        if(position >= 0){
            users.remove(position);
        }
    }

    synchronized public List<Map<String, Object>> getConnectedUsers(){
        return users;
    }

    synchronized public Map<String, Object> hasUserInList(int id){
        for(Map<String, Object> map: users){
            int userId = (int) map.get("id");
            if(userId == id){
                return map;
            }
        }
        return null;
    }
    
    synchronized public void setLock(int receiver_id, CountDownLatch latch){
        Map<String, Object> receiverUser = hasUserInList(receiver_id);
        if(receiverUser != null){
            receiverUser.put("lock", latch);
        }
    }

    synchronized public CountDownLatch getLock(int receiver_id){
        CountDownLatch latch = null;
        Map<String, Object> receiverUser = hasUserInList(receiver_id);
        if(receiverUser != null){
            latch = (CountDownLatch) receiverUser.get("lock");
        }
        return latch;
    }

    synchronized public boolean getAliveState(Socket socket){
        boolean result = false;
        int index = getIndex(socket);
        if(index >= 0){
          result = (boolean)  users.get(index).get("state");
        }
        return result;
    }

    synchronized public void setAliveState(Socket socket, boolean state){
        int index = getIndex(socket);
        if(index >= 0){
            users.get(index).put("isAlive", state);
        }
    }

    synchronized public void setTransactionState(Socket socket, boolean state){
        int index = getIndex(socket);
        if(index >= 0){
            Map<String, Object> map = users.get(index);
            map.put("state", state);
        }
    }

    synchronized public boolean getTransactionState(Socket socket){
        boolean state = false;
        int index = getIndex(socket);
        if(index >= 0){
            state = (boolean) users.get(index).get("state");
        }
        return state;
    }
    
    synchronized public void deleteFromId(int id, Socket receiverSocket){
        if(id != 0){
            for(int x = 0; x < users.size(); x++){
                int user_id = (int) users.get(x).get("id");
                if(user_id == id){
                    users.remove(x);
                    return;
                }
            }
        }else if(receiverSocket != null){
            removeConnectedUser(0, receiverSocket);
        }
    }

}
