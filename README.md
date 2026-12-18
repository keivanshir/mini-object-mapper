# mini-object-mapper - custom converters

`ConverterRegistry` lets an application register conversions without changing the mapper.
The project remains compatible with Java 8.

## Map to object

```java
ConverterRegistry converters = new ConverterRegistry();
converters.register(String.class, LocalDate.class, LocalDate::parse);

MyDto dto = MapToObjectConverter.convert(sourceMap, MyDto.class, converters);
```

Custom converters are applied recursively, including to nested object fields, collection
items, map keys/values and array elements. They are checked before the mapper's built-in
conversion rules. If several converters match, the most-specific registered source type wins.

## Object to map

The output type of a field is not known in advance during object-to-map conversion, so this
direction has a dedicated registration method whose converter may return any map-compatible
value:

```java
ConverterRegistry converters = new ConverterRegistry();
converters.registerObjectToMapConverter(LocalDate.class, LocalDate::toString);

Map<String, Object> result = ObjectToMapConverter.toMap(myObject, 3, converters);
```

This converter is also applied recursively to nested values. For a custom object that should
be represented as a map, the converter can return a `Map`.

## Other registry operations

```java
converters.canConvert(String.class, LocalDate.class);
converters.unregister(String.class, LocalDate.class);
converters.unregisterObjectToMapConverter(LocalDate.class);
```

Registering an already registered source/target pair replaces its previous converter.
The original static converter methods remain available and use an empty registry, preserving
backward compatibility.