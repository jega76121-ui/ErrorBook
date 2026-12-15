package com.errorbook.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Creates the SQLite DataSource. The database folder and file are created automatically.
 * SQLite allows one writer at a time, so the pool holds exactly one connection.
 */
@Configuration
public class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);

    @Bean
    public HikariDataSource dataSource(@Value("${errorbook.db.path:data/errorbook.db}") String dbPath) throws IOException {
        Path file = Path.of(dbPath).toAbsolutePath().normalize();
        Path folder = file.getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }
        String url = "jdbc:sqlite:" + file.toString().replace('\\', '/') + "?foreign_keys=true&busy_timeout=10000";
        log.info("SQLite database file: {}", file);

        HikariConfig config = new HikariConfig();
        config.setPoolName("errorbook-sqlite");
        config.setDriverClassName("org.sqlite.JDBC");
        config.setJdbcUrl(url);
        config.setMaximumPoolSize(1);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(30_000);
        return new HikariDataSource(config);
    }
}
