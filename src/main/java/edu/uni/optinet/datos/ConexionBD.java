package edu.uni.optinet.datos;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Único punto del sistema que sabe conectarse a SQL Server (Singleton, Guía 05).
 *
 * Usa un pool de conexiones HikariCP. Las credenciales NO están en el código:
 * se leen de db.properties, que está excluido por .gitignore (Guía 05 y semana 9).
 *  1. Primero busca ./db.properties junto al .jar (PC de despliegue).
 *  2. Si no existe, usa src/main/resources/db.properties.
 * Para crearlo, copie db.properties.example como db.properties.
 *
 * Cada DAO pide una conexión con obtener() dentro de un try-with-resources;
 * al cerrarla, la conexión vuelve al pool.
 */
public final class ConexionBD {

    private static final String ARCHIVO = "db.properties";
    private static HikariDataSource pool;

    private ConexionBD() {
    }

    public static synchronized Connection obtener() throws SQLException {
        if (pool == null || pool.isClosed()) {
            pool = new HikariDataSource(crearConfiguracion());
        }
        return pool.getConnection();
    }

    public static synchronized void cerrar() {
        if (pool != null && !pool.isClosed()) {
            pool.close();
        }
    }

    private static HikariConfig crearConfiguracion() {
        Properties props = cargarPropiedades();
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(props.getProperty("db.url"));
        config.setUsername(props.getProperty("db.usuario"));
        config.setPassword(props.getProperty("db.clave"));
        config.setMaximumPoolSize(Integer.parseInt(props.getProperty("db.pool.max", "10")));
        config.setPoolName("OptiNetPool");
        return config;
    }

    private static Properties cargarPropiedades() {
        Properties props = new Properties();
        Path externo = Path.of(ARCHIVO);
        try (InputStream in = Files.exists(externo)
                ? Files.newInputStream(externo)
                : ConexionBD.class.getClassLoader().getResourceAsStream(ARCHIVO)) {
            if (in == null) {
                throw new IllegalStateException(
                        "No se encontró " + ARCHIVO + ". Copie db.properties.example como db.properties.");
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Error leyendo " + ARCHIVO, e);
        }
        return props;
    }
}
