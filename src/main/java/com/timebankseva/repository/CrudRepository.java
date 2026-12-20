package com.timebankseva.repository;

import java.util.List;
import java.util.Optional;

/**
 * Generic repository contract demonstrating Java Generics and interface abstraction.
 */
public interface CrudRepository<T, ID> {
    Optional<T> findById(ID id);

    List<T> findAll();

    long countAll();
}
