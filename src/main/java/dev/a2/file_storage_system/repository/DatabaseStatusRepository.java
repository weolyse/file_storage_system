package dev.a2.file_storage_system.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DatabaseStatusRepository {
    private final JdbcClient jdbc;
    public DatabaseStatusRepository(JdbcClient jdbc) { this.jdbc = jdbc; }
    public boolean isAvailable() { return jdbc.sql("SELECT 1").query(Integer.class).single() == 1; }
}
