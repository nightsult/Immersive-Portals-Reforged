package net.night.ipreforged.api.event;

import net.night.ipreforged.api.annotation.Stable;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;

@Stable
public final class ApiEvent<T> {

    private final Class<T> type;
    private final Function<T[], T> combiner;
    private volatile T[] listeners;
    private volatile T invoker;

    private ApiEvent(Class<T> type, Function<T[], T> combiner) {
        this.type = type;
        this.combiner = combiner;
        this.listeners = newArray(0);
        this.invoker = combiner.apply(this.listeners);
    }

    public static <T> ApiEvent<T> create(Class<T> type, Function<T[], T> combiner) {
        return new ApiEvent<>(Objects.requireNonNull(type), Objects.requireNonNull(combiner));
    }

    public synchronized void register(T listener) {
        Objects.requireNonNull(listener, "listener");
        T[] next = Arrays.copyOf(listeners, listeners.length + 1);
        next[next.length - 1] = listener;
        listeners = next;
        invoker = combiner.apply(next);
    }

    public T invoker() {
        return invoker;
    }

    public boolean hasListeners() {
        return listeners.length > 0;
    }

    @SuppressWarnings("unchecked")
    private T[] newArray(int size) {
        return (T[]) Array.newInstance(type, size);
    }
}
