package com.avelc.cgc.core.scheduler;

public interface TaskHandle {
    long getTaskId();
    void cancel();
    boolean isCancelled();
    boolean isDone();
}
