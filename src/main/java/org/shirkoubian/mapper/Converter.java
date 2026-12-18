package org.shirkoubian.mapper;

public interface Converter <S,T> {
    T convert(S source);
}
