package dev.diogo.notificationchannelcollapse;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class Reflection {
    private Reflection() {
    }

    static Object call(Object receiver, String methodName, Object... args) throws Exception {
        Method method = findMethod(receiver.getClass(), methodName, args);
        method.setAccessible(true);
        return method.invoke(receiver, args);
    }

    static Object getField(Object receiver, String fieldName) throws Exception {
        Field field = findField(receiver.getClass(), fieldName);
        field.setAccessible(true);
        return field.get(receiver);
    }

    static int getIntField(Object receiver, String fieldName, int fallback) {
        try {
            return ((Number) getField(receiver, fieldName)).intValue();
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    static void setBooleanField(Object receiver, String fieldName, boolean value) throws Exception {
        Field field = findField(receiver.getClass(), fieldName);
        field.setAccessible(true);
        field.setBoolean(receiver, value);
    }

    private static Field findField(Class<?> type, String fieldName) throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(fieldName);
    }

    private static Method findMethod(Class<?> type, String methodName, Object[] args) throws NoSuchMethodException {
        Class<?> current = type;
        while (current != null) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(methodName) && parametersMatch(method.getParameterTypes(), args)) {
                    return method;
                }
            }
            current = current.getSuperclass();
        }
        throw new NoSuchMethodException(methodName + "/" + args.length);
    }

    private static boolean parametersMatch(Class<?>[] parameterTypes, Object[] args) {
        if (parameterTypes.length != args.length) {
            return false;
        }
        for (int i = 0; i < parameterTypes.length; i++) {
            if (args[i] == null) {
                continue;
            }
            Class<?> parameterType = wrapPrimitive(parameterTypes[i]);
            if (!parameterType.isAssignableFrom(args[i].getClass())) {
                return false;
            }
        }
        return true;
    }

    private static Class<?> wrapPrimitive(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        return Void.class;
    }
}
