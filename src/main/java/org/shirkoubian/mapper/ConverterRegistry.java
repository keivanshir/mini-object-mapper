package org.shirkoubian.mapper;

import java.util.ArrayList;
import java.util.List;

public class ConverterRegistry {
    private final List<Registration<?, ?>> registrations = new ArrayList<Registration<?, ?>>();
    private final List<ObjectToMapRegistration<?>> objectToMapRegistrations = new ArrayList<ObjectToMapRegistration<?>>();

    public synchronized <S, T> void register(Class<S> sourceType, Class<T> targetType, Converter<? super S, ? extends T> converter) {

        if (sourceType == null || targetType == null || converter == null) {
            throw new IllegalArgumentException("Source type, target type and converter must not be null");
        }

        // Re-registering the same pair replaces the previous converter.
        unregister(sourceType, targetType);
        registrations.add(new Registration<S, T>(sourceType, targetType, converter));
    }

    /**
     * Registers a converter used specifically when an object is converted to a Map.
     * Unlike register(sourceType, targetType, converter), the result may be any
     * value supported by the Map representation (for example String, Number or Map).
     */
    public synchronized <S> void registerObjectToMapConverter(Class<S> sourceType, Converter<? super S, ?> converter) {
        if (sourceType == null || converter == null) {
            throw new IllegalArgumentException("Source type and converter must not be null");
        }
        unregisterObjectToMapConverter(sourceType);
        objectToMapRegistrations.add(new ObjectToMapRegistration<S>(sourceType, converter));
    }

    public synchronized void unregisterObjectToMapConverter(Class<?> sourceType) {
        if (sourceType == null) {
            throw new IllegalArgumentException("Source type must not be null");
        }
        for (int i = objectToMapRegistrations.size() - 1; i >= 0; i--) {
            if (objectToMapRegistrations.get(i).sourceType.equals(sourceType)) {
                objectToMapRegistrations.remove(i);
            }
        }
    }

    public synchronized boolean canConvertObjectToMap(Class<?> sourceType) {
        return findObjectToMapRegistration(sourceType) != null;
    }

    public Object convertObjectToMap(Object source) {
        if (source == null) return null;

        ObjectToMapRegistration<?> registration;

        synchronized (this) {
            registration = findObjectToMapRegistration(source.getClass());
        }

        if (registration == null) {
            throw new IllegalArgumentException("No object-to-map converter registered for "
                    + source.getClass().getName());
        }

        return registration.convert(source);
    }

    private ObjectToMapRegistration<?> findObjectToMapRegistration(Class<?> actualSource) {
        ObjectToMapRegistration<?> bestMatch = null;
        for (ObjectToMapRegistration<?> registration : objectToMapRegistrations) {
            Class<?> registeredSource = wrapPrimitive(registration.sourceType);
            if (registeredSource.isAssignableFrom(wrapPrimitive(actualSource))
                    && (bestMatch == null || wrapPrimitive(bestMatch.sourceType).isAssignableFrom(registeredSource))) {
                bestMatch = registration;
            }
        }
        return bestMatch;
    }

    public synchronized void unregister(Class<?> sourceType, Class<?> targetType) {
        if (sourceType == null || targetType == null) {
            throw new IllegalArgumentException("Source and target types must not be null");
        }

        for (int i = registrations.size() - 1; i >= 0; i--) {
            Registration<?, ?> registration = registrations.get(i);
            if (registration.sourceType.equals(sourceType)
                    && registration.targetType.equals(targetType)) {
                registrations.remove(i);
            }
        }
    }

    public synchronized boolean canConvert(Class<?> sourceType, Class<?> targetType) {
        return findRegistration(sourceType, targetType) != null;
    }

    public <T> T convert(Object source, Class<T> targetType) {
        if (source == null) {
            return null;
        }
        if (targetType == null) {
            throw new IllegalArgumentException("Target type must not be null");
        }

        Registration<?, ?> registration;
        synchronized (this) {
            registration = findRegistration(source.getClass(), targetType);
        }

        if (registration == null) {
            throw new IllegalArgumentException(
                    "No converter registered from " + source.getClass().getName()
                    + " to " + targetType.getName());
        }

        Object converted = registration.convert(source);
        if (converted == null) {
            return null;
        }

        Class<?> expectedType = wrapPrimitive(targetType);
        if (!expectedType.isInstance(converted)) {
            throw new IllegalStateException(
                    "Converter registered for " + registration.sourceType.getName()
                            + " -> " + registration.targetType.getName()
                            + " returned " + converted.getClass().getName());
        }
        @SuppressWarnings("unchecked")
        T result = (T) converted;
        return result;
    }

    private Registration<?, ?> findRegistration(Class<?> actualSource, Class<?> requestedTarget) {
        Class<?> target = wrapPrimitive(requestedTarget);
        Registration<?, ?> bestMatch = null;

        for (Registration<?, ?> registration : registrations) {
            Class<?> registeredSource = wrapPrimitive(registration.sourceType);
            if (!wrapPrimitive(registration.targetType).equals(target)
                    || !registeredSource.isAssignableFrom(wrapPrimitive(actualSource))) {
                continue;
            }

            if (bestMatch == null || wrapPrimitive(bestMatch.sourceType).isAssignableFrom(registeredSource)) {
                bestMatch = registration;
            }
        }

        return bestMatch;
    }

    private static Class<?> wrapPrimitive(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == double.class) return Double.class;
        if (type == float.class) return Float.class;
        if (type == short.class) return Short.class;
        if (type == byte.class) return Byte.class;
        if (type == boolean.class) return Boolean.class;
        if (type == char.class) return Character.class;
        return type;
    }

    private static final class ObjectToMapRegistration<S> {
        private final Class<S> sourceType;
        private final Converter<? super S, ?> converter;

        private ObjectToMapRegistration(Class<S> sourceType, Converter<? super S, ?> converter) {
            this.sourceType = sourceType;
            this.converter = converter;
        }

        @SuppressWarnings("unchecked")
        private Object convert(Object source) {
            return converter.convert((S) source);
        }
    }

    private static final class Registration<S, T> {
        private final Class<S> sourceType;
        private final Class<T> targetType;
        private final Converter<? super S, ? extends T> converter;

        private Registration(Class<S> sourceType, Class<T> targetType,
                             Converter<? super S, ? extends T> converter) {
            this.sourceType = sourceType;
            this.targetType = targetType;
            this.converter = converter;
        }

        @SuppressWarnings("unchecked")
        private Object convert(Object source) {
            return converter.convert((S) source);
        }
    }
}
