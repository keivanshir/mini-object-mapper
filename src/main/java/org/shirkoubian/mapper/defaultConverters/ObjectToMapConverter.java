package org.shirkoubian.mapper.defaultConverters;

import org.shirkoubian.mapper.ConverterRegistry;
import org.shirkoubian.mapper.annotations.MapIgnore;
import org.shirkoubian.mapper.annotations.MapName;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;

public class ObjectToMapConverter {


    private ObjectToMapConverter() {
    }


    public static Object convert(Object object) {
        return convert(object, 2, new ConverterRegistry());
    }

    public static Object convert(Object object, ConverterRegistry registry) {
        return convert(object, 2, registry);
    }
    /**
     * Public entry point.
     */
    public static Object convert(Object object, int maxDepth) {
        return convert(object, maxDepth, new ConverterRegistry());
    }

    public static Object convert(Object object, int maxDepth, ConverterRegistry registry) {
        if (object == null) return null;
        if (registry == null) throw new IllegalArgumentException("ConverterRegistry must not be null");
        return convertValue(object, new IdentityHashMap<Object, Boolean>(), 0, maxDepth, registry);
    }

    public static Map<String, Object> toMap(Object object, int maxDepth) {
        return toMap(object, maxDepth, new ConverterRegistry());
    }

    public static Map<String, Object> toMap(Object object, int maxDepth, ConverterRegistry registry) {
        Object result = convertValue(object, new IdentityHashMap<Object, Boolean>(), 0, maxDepth, registry);

        if (!(result instanceof Map)) {
            throw new IllegalArgumentException(
                    "Input must be an object that converts to a Map"
            );
        }

        return (Map<String, Object>) result;
    }

    /**
     * Converts an ordinary Java object into a Map.
     */
    private static Map<String, Object> convertObject(Object object, IdentityHashMap<Object, Boolean> visited, int currentDepth, int maxDepth, ConverterRegistry registry) {

        if (visited.containsKey(object)) {
            throw new IllegalArgumentException("Circular reference detected: " + object.getClass().getName());
        }

        visited.put(object, Boolean.TRUE);

        try {
            Map<String, Object> result = new LinkedHashMap<String, Object>();

            for (Field field : getAllFields(object.getClass())) {

                int modifiers = field.getModifiers();

                // maybe add the ignore annotation here
                if (field.isAnnotationPresent(MapIgnore.class) || Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers) || field.isSynthetic()) {
                    continue;
                }

                try {
                    field.setAccessible(true);

                    Object value = field.get(object);

                    result.put(getMapFieldName(field), convertValue(value, visited,currentDepth + 1, maxDepth, registry));

                } catch (IllegalAccessException e) {
                    throw new RuntimeException("Cannot access field: " + field.getName(), e);
                }
            }

            return result;

        } finally {
            visited.remove(object);
        }
    }

    /**
     * Converts any supported value.
     */
    private static Object convertValue(Object value, IdentityHashMap<Object, Boolean> visited, int currentDepth, int maxDepth, ConverterRegistry registry) {

        if (value == null) {
            return null;
        }

        Class<?> type = value.getClass();

        if (registry.canConvertObjectToMap(type)) {
            return registry.convertObjectToMap(value);
        }
        if (registry.canConvert(type, Map.class)) {
            return registry.convert(value, (Class<Map>) Map.class);
        }

        // Simple values
        if (isSimpleType(type)) {
            return value;
        }

        // Stop expanding nested objects
        if (currentDepth >= maxDepth) {
            return null;
        }

        // Collections
        if (value instanceof Collection) {

            if (visited.containsKey(value)) {throw new IllegalArgumentException("Circular collection reference detected");}

            visited.put(value, Boolean.TRUE);

            try {
                List<Object> result = new ArrayList<Object>();

                for (Object element : (Collection<?>) value) {
                    result.add(convertValue(element, visited, currentDepth, maxDepth, registry));
                }

                return result;

            } finally {
                visited.remove(value);
            }
        }

        // Arrays
        if (type.isArray()) {

            List<Object> result = new ArrayList<Object>();

            int length = Array.getLength(value);

            for (int i = 0; i < length; i++) {
                result.add(convertValue(Array.get(value, i), visited, currentDepth, maxDepth, registry));
            }

            return result;
        }

        // Maps
        if (value instanceof Map) {

            if (visited.containsKey(value)) {
                throw new IllegalArgumentException("Circular map reference detected");
            }

            visited.put(value, Boolean.TRUE);

            try {
                Map<Object, Object> result = new LinkedHashMap<Object, Object>();

                for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {

                    Object key = convertValue(entry.getKey(), visited, currentDepth, maxDepth, registry);
                    Object mapValue = convertValue(entry.getValue(), visited, currentDepth, maxDepth, registry);

                    result.put(key, mapValue);
                }

                return result;

            } finally {
                visited.remove(value);
            }
        }

        // Ordinary objects
        return convertObject(value, visited, currentDepth, maxDepth, registry);
    }

    /**
     * Determines whether a class represents a simple value.
     */
    private static boolean isSimpleType(Class<?> type) {

        return type.isPrimitive()
                || type.equals(String.class)
                || Number.class.isAssignableFrom(type)
                || type.equals(Boolean.class)
                || type.equals(Character.class)
                || type.isEnum()
                || type.equals(UUID.class)
                || Date.class.isAssignableFrom(type)
                || type.equals(Class.class);
    }

    /**
     * Retrieves fields from the class and its superclasses.
     */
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
