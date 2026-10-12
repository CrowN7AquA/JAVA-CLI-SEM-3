package com.nowline;

import java.sql.SQLException;
import java.util.List;

public interface GenericRepository<T> {
    List<T> findAll() throws SQLException;
    T findById(int id) throws SQLException;
}
