package com.chatApp.workers;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Worker {
    private final ExecutorService workerThreads = Executors.newFixedThreadPool(50);
    private static final Worker instance = new Worker();

    public static Worker getPool(){
        return instance;
    }

    public ExecutorService getIdleThread(){
        return workerThreads;
    }

    private Worker(){}
}
