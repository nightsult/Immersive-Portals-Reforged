package net.night.ipreforged.rpc;

import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.remote.RemoteSide;
import net.night.ipreforged.net.RpcPayload;
import net.night.nightlib.api.ProfiledSection;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class RpcHandler {

    private static final int LOG_BUDGET = 64;
    private static final int CHAT_BUDGET = 5;
    private static final AtomicInteger LOGGED = new AtomicInteger();
    private static final AtomicInteger SHOWN = new AtomicInteger();

    private static final int EXACT = 0;
    private static final int WIDER = 1;
    private static final int ANY = 2;
    private static final int GSON = 3;

    private record Fit(Object value, int cost) {
    }

    private record Bound(Method method, Object[] args, int cost) {
    }

    private RpcHandler() {
    }

    public static void onServerCall(ServerPlayer player, RpcPayload call) {
        Throwable problem;
        try (ProfiledSection ignored = Reforged.PROFILER.start("remote_calls")) {
            problem = run(call, RemoteSide.SERVER, player, player.level().registryAccess());
        }
        if (problem != null) {
            report("from " + player.getName().getString(), call, problem);
            if (SHOWN.getAndIncrement() < CHAT_BUDGET) {
                player.sendSystemMessage(Component.literal("The server could not run a remote call ("
                    + call.target() + "); its log says why.").withStyle(ChatFormatting.RED));
            }
        }
    }

    public static boolean mayShow() {
        return SHOWN.getAndIncrement() < CHAT_BUDGET;
    }

    public static Throwable run(RpcPayload call, RemoteSide side, ServerPlayer caller, RegistryAccess registries) {
        try {
            List<Method> methods = RpcMethods.find(call.target(), side);
            if (methods.isEmpty()) {
                throw new RpcException("no public static method of that name is marked @RemoteEntry(RemoteSide."
                    + side.name() + ")");
            }
            Object[] values;
            try {
                values = RpcCodec.decode(call.arguments(), registries);
            } catch (RuntimeException e) {
                throw new RpcException("unreadable arguments (" + e.getMessage() + ")");
            }
            int lead = side == RemoteSide.SERVER ? 1 : 0;
            Bound bound = choose(methods, values, lead);
            if (lead == 1) {
                bound.args()[0] = caller;
            }
            bound.method().invoke(null, bound.args());
            return null;
        } catch (InvocationTargetException e) {
            return e.getCause() != null ? e.getCause() : e;
        } catch (IllegalAccessException e) {
            return new RpcException("the method cannot be reached (" + e.getMessage() + ")");
        } catch (RpcException e) {
            return e;
        } catch (RuntimeException | LinkageError e) {
            return e;
        }
    }

    public static void report(String where, RpcPayload call, Throwable problem) {
        if (!(problem instanceof RpcException)) {
            Reforged.PROFILER.reportError("remote_calls", problem);
        }
        int count = LOGGED.incrementAndGet();
        if (count > LOG_BUDGET) {
            return;
        }
        if (problem instanceof RpcException) {
            Reforged.LOG.warn("Remote call {} {} refused: {}", call.target(), where, problem.getMessage());
        } else {
            Reforged.LOG.warn("Remote call {} {} failed", call.target(), where, problem);
        }
        if (count == LOG_BUDGET) {
            Reforged.LOG.warn("Remote calls: further problems are not logged in this session");
        }
    }

    private static Bound choose(List<Method> methods, Object[] values, int lead) {
        Bound best = null;
        boolean tied = false;
        for (Method method : methods) {
            Class<?>[] types = method.getParameterTypes();
            if (types.length != values.length + lead) {
                continue;
            }
            Type[] generics = method.getGenericParameterTypes();
            Object[] args = new Object[types.length];
            int cost = 0;
            boolean fits = true;
            for (int i = 0; i < values.length && fits; i++) {
                Fit fit = fit(values[i], types[i + lead], generics[i + lead]);
                if (fit == null) {
                    fits = false;
                } else {
                    args[i + lead] = fit.value();
                    cost += fit.cost();
                }
            }
            if (!fits) {
                continue;
            }
            if (best == null || cost < best.cost()) {
                best = new Bound(method, args, cost);
                tied = false;
            } else if (cost == best.cost()) {
                tied = true;
            }
        }
        if (best == null) {
            StringBuilder sent = new StringBuilder();
            for (Object value : values) {
                sent.append(sent.length() == 0 ? "" : ", ").append(RpcCodec.describe(value));
            }
            throw new RpcException("no marked method of that name takes (" + sent + ")");
        }
        if (tied) {
            throw new RpcException("the arguments fit several overloads equally well");
        }
        return best;
    }

    private static Fit fit(Object value, Class<?> type, Type generic) {
        if (value == null) {
            return type.isPrimitive() ? null : new Fit(null, EXACT);
        }
        if (value instanceof RpcCodec.EnumName name) {
            if (type.isEnum()) {
                for (Object constant : type.getEnumConstants()) {
                    if (((Enum<?>) constant).name().equals(name.name())) {
                        return new Fit(constant, EXACT);
                    }
                }
            }
            return null;
        }
        if (value instanceof RpcCodec.Json json) {
            try {
                Object read = RpcCodec.GSON.fromJson(json.text(), generic);
                return read == null && type.isPrimitive() ? null : new Fit(read, GSON);
            } catch (RuntimeException e) {
                return null;
            }
        }
        Class<?> boxed = box(type);
        if (boxed == value.getClass()) {
            return new Fit(value, EXACT);
        }
        if (type.isPrimitive()) {
            Object widened = widen(value, type);
            return widened == null ? null : new Fit(widened, WIDER);
        }
        if (!boxed.isInstance(value)) {
            return null;
        }
        return new Fit(value, boxed == Object.class ? ANY : WIDER);
    }

    private static Object widen(Object value, Class<?> type) {
        int from = rank(value);
        int to = rank(type);
        if (from < 0 || to < 0 || to <= from || type == char.class) {
            return null;
        }
        double asDouble = value instanceof Character c ? c : ((Number) value).doubleValue();
        long asLong = value instanceof Character c ? c : ((Number) value).longValue();
        if (type == short.class) {
            return (short) asLong;
        } else if (type == int.class) {
            return (int) asLong;
        } else if (type == long.class) {
            return asLong;
        } else if (type == float.class) {
            return value instanceof Long l ? (float) l : (float) asDouble;
        } else {
            return value instanceof Long l ? (double) l : asDouble;
        }
    }

    private static int rank(Object value) {
        if (value instanceof Byte) {
            return 1;
        } else if (value instanceof Short || value instanceof Character) {
            return 2;
        } else if (value instanceof Integer) {
            return 3;
        } else if (value instanceof Long) {
            return 4;
        } else if (value instanceof Float) {
            return 5;
        } else if (value instanceof Double) {
            return 6;
        }
        return -1;
    }

    private static int rank(Class<?> type) {
        if (type == byte.class) {
            return 1;
        } else if (type == short.class) {
            return 2;
        } else if (type == int.class || type == char.class) {
            return 3;
        } else if (type == long.class) {
            return 4;
        } else if (type == float.class) {
            return 5;
        } else if (type == double.class) {
            return 6;
        }
        return -1;
    }

    private static Class<?> box(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        } else if (type == boolean.class) {
            return Boolean.class;
        } else if (type == byte.class) {
            return Byte.class;
        } else if (type == short.class) {
            return Short.class;
        } else if (type == char.class) {
            return Character.class;
        } else if (type == int.class) {
            return Integer.class;
        } else if (type == long.class) {
            return Long.class;
        } else if (type == float.class) {
            return Float.class;
        } else {
            return Double.class;
        }
    }
}
