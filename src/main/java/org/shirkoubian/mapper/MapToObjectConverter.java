package org.shirkoubian.mapper;

import java.lang.reflect.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;

public class MapToObjectConverter {

    private MapToObjectConverter() {
    }

    public static <T> T convert(Map<String, Object> map, Class<T> targetClass) {
        if (map == null) {
            return null;
        }

        return targetClass.cast(convertValue(map, targetClass));
    }

    private static Object convertValue(Object value, Type targetType) {
        if (value == null) {
            return null;
        }
        if (targetType instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) targetType;
            Type rawType = parameterizedType.getRawType();

            if (rawType instanceof Class) {
                Class<?> rawClass = (Class<?>) rawType;

                if (Collection.class.isAssignableFrom(rawClass)) {
                    return convertCollection(value, rawClass, parameterizedType.getActualTypeArguments()[0]);
                }

                if (Map.class.isAssignableFrom(rawClass)) {
                    return convertMap(
                            value,
                            rawClass,
                            parameterizedType.getActualTypeArguments()[0],
                            parameterizedType.getActualTypeArguments()[1]
                    );
                }
            }

            return convertValue(value, rawType);
        }

        if (!(targetType instanceof Class)) {
            throw new IllegalArgumentException("Unsupported target type: " + targetType);
        }

        Class<?> targetClass = (Class<?>) targetType;

        // Handle null-compatible and simple values.
        if (targetClass.isAssignableFrom(value.getClass())) {
            return value;
        }

        if (targetClass.isPrimitive() || isSimpleType(targetClass)) {
            return convertSimpleValue(value, targetClass);
        }

        // Handle arrays.
        if (targetClass.isArray()) {
            return convertArray(value, targetClass.getComponentType());
        }

        // Handle collections without generic information.
        if (Collection.class.isAssignableFrom(targetClass)) {
            return convertCollection(value, targetClass, Object.class);
        }

        // Handle maps without generic information.
        if (Map.class.isAssignableFrom(targetClass)) {
            return convertMap(value, targetClass, Object.class, Object.class);
        }

        // Handle ordinary objects.
        if (value instanceof Map) {
            return convertObject((Map<?, ?>) value, targetClass);
        }

        throw new IllegalArgumentException(
                "Cannot convert " + value.getClass().getName()
                        + " to " + targetClass.getName()
        );
    }


    private static Object convertObject(Map<?, ?> map, Class<?> targetClass) {

        Object instance = createInstance(targetClass);

        for (Field field : getAllFields(targetClass)) {

            int modifiers = field.getModifiers();

            if (Modifier.isStatic(modifiers)
                    || Modifier.isFinal(modifiers)
                    || Modifier.isTransient(modifiers)
                    || field.isSynthetic()
                    || field.isAnnotationPresent(MapIgnore.class)) {
                continue;
            }

            String mapFieldName = getMapFieldName(field);

            if (!map.containsKey(mapFieldName)) {
                continue;
            }

            Object value = map.get(mapFieldName);

            // A null value cannot be assigned to a primitive field.
            if (value == null && field.getType().isPrimitive()) {
                continue;
            }

            try {
                field.setAccessible(true);

                Object convertedValue = convertValue(value, field.getGenericType());

                field.set(instance, convertedValue);

            } catch (IllegalAccessException e) {
                throw new RuntimeException(
                        "Cannot set field: " + field.getName(), e
                );
            }
        }

        return instance;
    }

    private static Object convertCollection(
            Object value,
            Class<?> collectionClass,
            Type elementType) {

        if (!(value instanceof Collection)) {
            throw new IllegalArgumentException(
                    "Expected a Collection but received: " + value.getClass().getName()
            );
        }

        Collection<Object> result = createCollection(collectionClass);

        for (Object element : (Collection<?>) value) {
            result.add(convertValue(element, elementType));
        }

        return result;
    }

    private static Object convertMap(
            Object value,
            Class<?> mapClass,
            Type keyType,
            Type valueType) {

        if (!(value instanceof Map)) {
            throw new IllegalArgumentException(
                    "Expected a Map but received: " + value.getClass().getName()
            );
        }

        Map<Object, Object> result = createMap(mapClass);

        Map<?, ?> source = (Map<?, ?>) value;

        for (Map.Entry<?, ?> entry : source.entrySet()) {

            Object key = convertValue(entry.getKey(), keyType);
            Object mapValue = convertValue(entry.getValue(), valueType);

            result.put(key, mapValue);
        }

        return result;
    }

    private static Object convertArray(Object value, Class<?> componentType) {

        if (!(value instanceof Collection) && !value.getClass().isArray()) {
            throw new IllegalArgumentException(
                    "Expected a Collection or Array but received: " + value.getClass().getName()
            );
        }

        int length = value instanceof Collection
                ? ((Collection<?>) value).size()
                : Array.getLength(value);

        Object result = Array.newInstance(componentType, length);

        for (int i = 0; i < length; i++) {

            Object element = value instanceof Collection
                    ? getCollectionElement((Collection<?>) value, i)
                    : Array.get(value, i);

            Array.set(result, i, convertValue(element, componentType));
        }

        return result;
    }

    private static Object getCollectionElement(Collection<?> collection, int index) {

        int currentIndex = 0;

        for (Object element : collection) {
            if (currentIndex == index) {
                return element;
            }

            currentIndex++;
        }

        return null;
    }

    private static Object convertSimpleValue(Object value, Class<?> targetClass) {

        if (value == null) {
            return null;
        }

        if (targetClass.isAssignableFrom(value.getClass())) {
            return value;
        }

        // Convert to String.
        if (targetClass == String.class) {
            return String.valueOf(value);
        }

        // Convert numeric values.
        if (Number.class.isAssignableFrom(wrapPrimitive(targetClass))) {

            Number number;

            if (value instanceof Number) {
                number = (Number) value;
            } else {
                number = new BigDecimal(value.toString());
            }

            Class<?> wrappedClass = wrapPrimitive(targetClass);

            if (wrappedClass == Byte.class) {
                return number.byteValue();
            }

            if (wrappedClass == Short.class) {
                return number.shortValue();
            }

            if (wrappedClass == Integer.class) {
                return number.intValue();
            }

            if (wrappedClass == Long.class) {
                return number.longValue();
            }

            if (wrappedClass == Float.class) {
                return number.floatValue();
            }

            if (wrappedClass == Double.class) {
                return number.doubleValue();
            }

            if (wrappedClass == BigInteger.class) {
                return new BigInteger(number.toString());
            }

            if (wrappedClass == BigDecimal.class) {
                return new BigDecimal(number.toString());
            }
        }

        // Convert Boolean.
        if (targetClass == Boolean.class || targetClass == boolean.class) {

            if (value instanceof Boolean) {
                return value;
            }

            if ("true".equalsIgnoreCase(value.toString())) {
                return true;
            }

            if ("false".equalsIgnoreCase(value.toString())) {
                return false;
            }

            throw new IllegalArgumentException(
                    "Cannot convert value to Boolean: " + value
            );
        }

        // Convert Character.
        if (targetClass == Character.class || targetClass == char.class) {

            String stringValue = value.toString();

            if (stringValue.length() == 1) {
                return stringValue.charAt(0);
            }

            throw new IllegalArgumentException(
                    "Cannot convert value to Character: " + value
            );
        }

        // Convert UUID.
        if (targetClass == UUID.class) {
            return UUID.fromString(value.toString());
        }

        // Convert Enum.
        if (targetClass.isEnum()) {
            return Enum.valueOf(
                    (Class<? extends Enum>) targetClass,
                    value.toString()
            );
        }

        throw new IllegalArgumentException(
                "Unsupported simple conversion from "
                        + value.getClass().getName()
                        + " to " + targetClass.getName()
        );
    }

    private static boolean isSimpleType(Class<?> type) {

        return type == String.class
                || Number.class.isAssignableFrom(wrapPrimitive(type))
                || type == Boolean.class
                || type == boolean.class
                || type == Character.class
                || type == char.class
                || type.isEnum()
                || type == UUID.class;
    }

    private static Class<?> wrapPrimitive(Class<?> type) {

        if (!type.isPrimitive()) {
            return type;
        }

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


    private static Object createInstance(Class<?> type) {

        try {
            Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);

            return constructor.newInstance();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Cannot create instance of " + type.getName()
                            + ". A no-argument constructor is required.",
                    e
            );
        }
    }

    private static Collection<Object> createCollection(Class<?> type) {

        if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {

            if (Set.class.isAssignableFrom(type)) {
                return new LinkedHashSet<Object>();
            }

            return new ArrayList<Object>();
        }

        return (Collection<Object>) createInstance(type);
    }

    private static Map<Object, Object> createMap(Class<?> type) {

        if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
            return new LinkedHashMap<Object, Object>();
        }

        return (Map<Object, Object>) createInstance(type);
    }

    private static List<Field> getAllFields(Class<?> type) {

        List<Field> fields = new ArrayList<Field>();

        while (type != null && type != Object.class) {
            fields.addAll(Arrays.asList(type.getDeclaredFields()));
            type = type.getSuperclass();
        }

        return fields;
    }

    private static String getMapFieldName(Field field) {

        MapName annotation = field.getAnnotation(MapName.class);

        if (annotation != null) {
            return annotation.name();
        }

        return field.getName();
    }
}
