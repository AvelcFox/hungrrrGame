package com.avelc.cgc.core.scheduler;

import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class TaskScheduler implements Tickable, Cleanable {
    private static final AtomicLong ID_GENERATOR = new AtomicLong(0);

    private final Map<Long, ScheduledTaskImpl> tasks = new ConcurrentHashMap<>();
    private final Map<String, Set<Long>> sessionTasks = new ConcurrentHashMap<>();
    private volatile long currentTick = 0;

    private static class ScheduledTaskImpl implements TaskHandle {
        final long id;
        final String sessionId; // null if global
        final Runnable runnable;
        final long initialDelay;
        final long period;
        final boolean repeating;
        volatile long nextExecutionTick;
        volatile boolean cancelled = false;
        volatile boolean done = false;

        ScheduledTaskImpl(long id, String sessionId, Runnable runnable, long initialDelay, long period, long currentTick) {
            this.id = id;
            this.sessionId = sessionId;
            this.runnable = runnable;
            this.initialDelay = initialDelay;
            this.period = period;
            this.repeating = period > 0;
            this.nextExecutionTick = currentTick + Math.max(0, initialDelay);
        }

        @Override
        public long getTaskId() {
            return id;
        }

        @Override
        public void cancel() {
            this.cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }

        @Override
        public boolean isDone() {
            return done || cancelled;
        }
    }

    @Override
    public synchronized void tick() {
        currentTick++;

        Iterator<Map.Entry<Long, ScheduledTaskImpl>> it = tasks.entrySet().iterator();
        while (it.hasNext()) {
            ScheduledTaskImpl task = it.next().getValue();

            if (task.cancelled) {
                removeTaskFromSessionIndex(task);
                it.remove();
                continue;
            }

            if (currentTick >= task.nextExecutionTick) {
                try {
                    task.runnable.run();
                } catch (Throwable t) {
                    System.err.printf("[TaskScheduler] Exception in scheduled task #%d: %s%n", task.id, t.getMessage());
                }

                if (task.repeating && !task.cancelled) {
                    task.nextExecutionTick = currentTick + task.period;
                } else {
                    task.done = true;
                    removeTaskFromSessionIndex(task);
                    it.remove();
                }
            }
        }
    }

    public TaskHandle runLater(Runnable runnable, long delayTicks) {
        return scheduleInternal(null, runnable, delayTicks, 0);
    }

    public TaskHandle runPeriodic(Runnable runnable, long initialDelayTicks, long periodTicks) {
        Preconditions.checkArgument(periodTicks > 0, "periodTicks must be > 0");
        return scheduleInternal(null, runnable, initialDelayTicks, periodTicks);
    }

    public TaskHandle runLater(String sessionId, Runnable runnable, long delayTicks) {
        Preconditions.checkNotNull(sessionId, "sessionId cannot be null");
        return scheduleInternal(sessionId, runnable, delayTicks, 0);
    }

    public TaskHandle runPeriodic(String sessionId, Runnable runnable, long initialDelayTicks, long periodTicks) {
        Preconditions.checkNotNull(sessionId, "sessionId cannot be null");
        Preconditions.checkArgument(periodTicks > 0, "periodTicks must be > 0");
        return scheduleInternal(sessionId, runnable, initialDelayTicks, periodTicks);
    }

    private TaskHandle scheduleInternal(String sessionId, Runnable runnable, long delayTicks, long periodTicks) {
        Preconditions.checkNotNull(runnable, "runnable cannot be null");
        long taskId = ID_GENERATOR.incrementAndGet();
        ScheduledTaskImpl task = new ScheduledTaskImpl(taskId, sessionId, runnable, delayTicks, periodTicks, currentTick);
        tasks.put(taskId, task);

        if (sessionId != null) {
            sessionTasks.computeIfAbsent(sessionId, k -> ConcurrentHashMap.newKeySet()).add(taskId);
        }
        return task;
    }

    public void cancelSessionTasks(String sessionId) {
        if (sessionId == null) return;
        Set<Long> taskIds = sessionTasks.remove(sessionId);
        if (taskIds != null) {
            for (Long id : taskIds) {
                ScheduledTaskImpl task = tasks.remove(id);
                if (task != null) {
                    task.cancel();
                }
            }
        }
    }

    private void removeTaskFromSessionIndex(ScheduledTaskImpl task) {
        if (task.sessionId != null) {
            Set<Long> set = sessionTasks.get(task.sessionId);
            if (set != null) {
                set.remove(task.id);
                if (set.isEmpty()) {
                    sessionTasks.remove(task.sessionId);
                }
            }
        }
    }

    public long getCurrentTick() {
        return currentTick;
    }

    @Override
    public void cleanup() {
        for (ScheduledTaskImpl task : tasks.values()) {
            task.cancel();
        }
        tasks.clear();
        sessionTasks.clear();
    }
}
