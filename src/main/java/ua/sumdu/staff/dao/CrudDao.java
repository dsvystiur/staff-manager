package ua.sumdu.staff.dao;

import java.util.List;
import java.util.Optional;

public interface CrudDao<T, ID> {
    List<T> findAll();

    Optional<T> findById(ID id);

    ID insert(T entity);

    boolean update(T entity);

    boolean delete(ID id);
}
