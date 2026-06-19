package com.appcrud.comunicacion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Carga la configuración de Oracle desde config.properties (no versionado en Git).
 */
public final class DatabaseConfig {

    private static final Properties PROPS = load();

    private DatabaseConfig() {
    }

    private static Properties load() {
        Properties props = new Properties();
        Path configPath = Path.of("config.properties");

        try (InputStream in = Files.exists(configPath)
                ? Files.newInputStream(configPath)
                : DatabaseConfig.class.getClassLoader().getResourceAsStream("config.properties")) {

            if (in == null) {
                throw new IllegalStateException(
                        "No se encontró config.properties. Copia config.example.properties a config.properties y rellena los valores.");
            }
            props.load(in);
        } catch (IOException ex) {
            throw new IllegalStateException("Error al leer config.properties: " + ex.getMessage(), ex);
        }

        return props;
    }

    public static String getJdbcUrl() {
        return PROPS.getProperty("db.url");
    }

    public static String getUser() {
        return PROPS.getProperty("db.user");
    }

    public static String getPassword() {
        return PROPS.getProperty("db.password");
    }
}
