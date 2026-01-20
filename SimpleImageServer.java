import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Iterator;


import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import org.json.JSONObject;

public class SimpleImageServer{
    private static final ExecutorService threads = Executors.newFixedThreadPool(50);
    
    public static void main(String[] args){
        try{
            HttpServer server = HttpServer.create(new InetSocketAddress("192.168.18.250", 8080), 0);

            server.createContext("/", new RequestHandler());
            server.setExecutor(null);
            server.start();
            System.out.println("server started at IP: 192.168.18.250 and port: 8080");
        }catch(Exception err){
            System.out.println("main: " + err.getClass().getName() + " " + err.getMessage());
        }
    }

    static class RequestHandler implements HttpHandler{
        @Override
        public void handle(HttpExchange request){
            threads.execute(() ->{
                
                FileInputStream fileStream = null;
                InputStream inStream = request.getRequestBody();
                OutputStream outStream = request.getResponseBody();

                try{

                    String mainMessage = new String(inStream.readAllBytes(), StandardCharsets.UTF_8).trim();

                    Map<String, Object> map = new HashMap<>();

                    JSONObject json = new JSONObject(mainMessage);
                
                    long offset = (long) json.getLong("offset");
                    String web_url = (String) json.getString("url");

                    File fl = new File(web_url);

                    if(!fl.exists()){
                        byte[] message = "File doesn't exists".getBytes(StandardCharsets.UTF_8);
                        request.getResponseHeaders().add("content-type", "text/plain");
                        request.sendResponseHeaders(400, message.length);
                        outStream.write(message);
                        outStream.flush();
                        return;                    
                    }

                    long fileSize = fl.length();
                    
                    if(offset >= fileSize){
                        byte[] message = "File already fetched completely".getBytes(StandardCharsets.UTF_8);
                        request.sendResponseHeaders(404, message.length);
                        outStream.write(message);
                        outStream.flush();
                        return;
                    }
                    
                    System.out.println(json);

                    fileStream = new FileInputStream(fl);
                    
                    request.getResponseHeaders().add("content-type", Files.probeContentType(fl.toPath()));
                    request.sendResponseHeaders(200, 0);
                    fileStream.skipNBytes(offset);
                    fileStream.transferTo(outStream);

                }catch(Exception err){
                        System.out.println("handle: " + err.getClass().getName() + " " + err.getMessage());
                }finally{
                    if(fileStream != null) try{fileStream.close();} catch(Exception e){}
                    if(inStream != null) try{inStream.close();}catch(Exception e){}
                    if(outStream != null) try{outStream.close();} catch(Exception e){}
                }
            });
            
        }
    }
}

