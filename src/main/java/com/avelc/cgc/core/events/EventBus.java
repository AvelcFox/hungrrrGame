package com.avelc.cgc.core.events;

import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class EventBus {
    private final Map<Class<? extends GameEvent>, List<SubscriptionRegistration<?>>> typedListeners = new ConcurrentHashMap<>();
    private final List<SubscriptionRegistration<GameEvent>> globalListeners = new CopyOnWriteArrayList<>();

    private static class SubscriptionRegistration<E extends GameEvent> implements Comparable<SubscriptionRegistration<?>> {
        final Class<E> eventClass;
        final EventPriority priority;
        final boolean ignoreCancelled;
        final Consumer<E> handler;
        volatile boolean active = true;

        SubscriptionRegistration(Class<E> eventClass, EventPriority priority, boolean ignoreCancelled, Consumer<E> handler) {
            this.eventClass = eventClass;
            this.priority = priority;
            this.ignoreCancelled = ignoreCancelled;
            this.handler = handler;
        }

        @Override
        public int compareTo(SubscriptionRegistration<?> other) {
            return Integer.compare(this.priority.getSlot(), other.priority.getSlot());
        }
    }

    public <E extends GameEvent> EventSubscription subscribe(Class<E> eventClass, Consumer<E> handler) {
        return subscribe(eventClass, EventPriority.NORMAL, false, handler);
    }

    public <E extends GameEvent> EventSubscription subscribe(Class<E> eventClass, EventPriority priority, Consumer<E> handler) {
        return subscribe(eventClass, priority, false, handler);
    }

    public synchronized <E extends GameEvent> EventSubscription subscribe(Class<E> eventClass, EventPriority priority, boolean ignoreCancelled, Consumer<E> handler) {
        Preconditions.checkNotNull(eventClass, "eventClass cannot be null");
        Preconditions.checkNotNull(priority, "priority cannot be null");
        Preconditions.checkNotNull(handler, "handler cannot be null");

        SubscriptionRegistration<E> reg = new SubscriptionRegistration<>(eventClass, priority, ignoreCancelled, handler);
        List<SubscriptionRegistration<?>> list = typedListeners.computeIfAbsent(eventClass, k -> new CopyOnWriteArrayList<>());
        list.add(reg);
        list.sort(Comparator.naturalOrder());

        return () -> {
            reg.active = false;
            list.remove(reg);
        };
    }

    public EventSubscription subscribeAll(Consumer<GameEvent> handler) {
        return subscribeAll(EventPriority.NORMAL, false, handler);
    }

    public synchronized EventSubscription subscribeAll(EventPriority priority, boolean ignoreCancelled, Consumer<GameEvent> handler) {
        Preconditions.checkNotNull(priority, "priority cannot be null");
        Preconditions.checkNotNull(handler, "handler cannot be null");

        SubscriptionRegistration<GameEvent> reg = new SubscriptionRegistration<>(GameEvent.class, priority, ignoreCancelled, handler);
        globalListeners.add(reg);
        globalListeners.sort(Comparator.naturalOrder());

        return () -> {
            reg.active = false;
            globalListeners.remove(reg);
        };
    }

    @SuppressWarnings("unchecked")
    public void dispatch(GameEvent event) {
        if (event == null) return;

        boolean isCancelled = (event instanceof Cancellable cancellable) && cancellable.isCancelled();

        // 1. Dispatch to global listeners
        for (SubscriptionRegistration<GameEvent> reg : globalListeners) {
            if (!reg.active) continue;
            if (isCancelled && reg.ignoreCancelled) continue;
            try {
                reg.handler.accept(event);
            } catch (Throwable t) {
                System.err.printf("[EventBus] Error in global listener for %s: %s%n", event.getTypeName(), t.getMessage());
            }
            if (event instanceof Cancellable cancellable) {
                isCancelled = cancellable.isCancelled();
            }
        }

        // 2. Dispatch to typed listeners (including superclasses of GameEvent)
        Class<?> clazz = event.getClass();
        while (clazz != null && GameEvent.class.isAssignableFrom(clazz)) {
            List<SubscriptionRegistration<?>> list = typedListeners.get(clazz);
            if (list != null) {
                for (SubscriptionRegistration<?> reg : list) {
                    if (!reg.active) continue;
                    if (isCancelled && reg.ignoreCancelled) continue;
                    try {
                        ((SubscriptionRegistration<GameEvent>) reg).handler.accept(event);
                    } catch (Throwable t) {
                        System.err.printf("[EventBus] Error in handler %s for %s: %s%n",
                                reg.handler, event.getTypeName(), t.getMessage());
                    }
                    if (event instanceof Cancellable cancellable) {
                        isCancelled = cancellable.isCancelled();
                    }
                }
            }
            clazz = clazz.getSuperclass();
        }
    }

    public void clear() {
        typedListeners.clear();
        globalListeners.clear();
    }
}
