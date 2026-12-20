package com.movie.features.catalog.service;

import com.fasterxml.jackson.core.type.TypeReference;

import java.util.function.Supplier;

public interface PublicCache {
    <T> T read(String name, TypeReference<T> type, Supplier<T> loader);
}
