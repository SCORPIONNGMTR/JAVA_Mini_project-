package com.nie.bdms.repository;

import java.util.List;
import java.util.Optional;

/**
 * Generic repository contract demonstrating Java generics and persistence abstraction.
 */
public interface Repository<T, ID> {
    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean deleteById(ID id);

    long count();
}
