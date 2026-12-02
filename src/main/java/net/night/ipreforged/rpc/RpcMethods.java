package net.night.ipreforged.rpc;

import net.minecraft.server.level.ServerPlayer;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.remote.RemoteEntry;
import net.night.ipreforged.api.remote.RemoteSide;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class RpcMethods {

    private static final int CACHE_LIMIT = 4096;
    private static final Map<String, Object> CACHE = new ConcurrentHashMap<>();

    private RpcMethods() {
    }

    static List<Method> find(String target, RemoteSide side) {
        String key = side.name() + ' ' + target;
        Object found = CACHE.get(key);
        if (found == null) {
            try {
                found = lookUp(target, side);
            } catch (RpcException refused) {
                found = refused;
            }
            if (CACHE.size() < CACHE_LIMIT) {
                CACHE.put(key, found);
            }
        }
        if (found instanceof RpcException refused) {
            throw refused;
        }
        @SuppressWarnings("unchecked")
        List<Method> methods = (List<Method>) found;
        return methods;
    }

    private static List<Method> lookUp(String target, RemoteSide side) {
        int split = target.lastIndexOf('#');
        if (split < 0) {
            split = target.lastIndexOf('.');
        }
        if (split <= 0 || split == target.length() - 1) {
            throw new RpcException("\"" + target + "\" is not of the form <class>#<method>");
        }
        String className = target.substring(0, split);
        String methodName = target.substring(split + 1);
        if (!isJavaName(methodName) || !isClassName(className)) {
            throw new RpcException("\"" + target + "\" is not of the form <class>#<method>");
        }
        Class<?> owner = load(className);
        List<Method> entries = new ArrayList<>();
        for (Method method : owner.getMethods()) {
            if (!method.getName().equals(methodName) || !Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            RemoteEntry mark = method.getAnnotation(RemoteEntry.class);
            if (mark == null || mark.value() != side) {
                continue;
            }
            if (side == RemoteSide.SERVER && (method.getParameterCount() == 0
                || !method.getParameterTypes()[0].isAssignableFrom(ServerPlayer.class))) {
                Reforged.LOG.warn("Remote calls: {} is marked @RemoteEntry(RemoteSide.SERVER) but its first parameter"
                    + " does not take the calling ServerPlayer; it cannot be called", method);
                continue;
            }
            method.trySetAccessible();
            entries.add(method);
        }
        return List.copyOf(entries);
    }

    private static Class<?> load(String className) {
        ClassLoader loader = RpcMethods.class.getClassLoader();
        String name = className;
        for (int attempt = 0; attempt < 4; attempt++) {
            try {
                return Class.forName(name, false, loader);
            } catch (ClassNotFoundException | LinkageError e) {
                int dot = name.lastIndexOf('.');
                if (dot < 0) {
                    break;
                }
                name = name.substring(0, dot) + '$' + name.substring(dot + 1);
            }
        }
        throw new RpcException("no class " + className + " here");
    }

    private static boolean isJavaName(String name) {
        if (name.isEmpty() || !Character.isJavaIdentifierStart(name.charAt(0))) {
            return false;
        }
        for (int i = 1; i < name.length(); i++) {
            if (!Character.isJavaIdentifierPart(name.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isClassName(String name) {
        for (String part : name.split("[.$]", -1)) {
            if (!isJavaName(part)) {
                return false;
            }
        }
        return true;
    }
}
