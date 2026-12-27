package com.lksupply.lksupply2.config;

import javax.sql.DataSource;
import java.sql.SQLException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class DatabaseHealth {
    private final DataSource db;
    public DatabaseHealth(DataSource db) { this.db = db; }

    @GetMapping("/health")
    public ResponseEntity<String> check() {
        try (var connection = db.getConnection()) {
            if (connection.isValid(2)) return ResponseEntity.ok("ok");
        } catch (SQLException ignored) {
            // Avoid exposing connection details.
        }
        return ResponseEntity.status(503).body("unavailable");
    }
}
