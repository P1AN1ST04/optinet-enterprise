package pe.edu.uni.optinet.util;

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
 * Pool de conexiones a SQL Server 2022 con HikariCP (Singleton).
 *
 * Lee la configuración de db.properties:
 *  1. Primero busca ./db.properties junto al .jar (para la PC de despliegue).
 *  2. Si no existe, usa el db.properties del classpath (src/main/resources).
 * Copiar db.properties.example como db.properties y poner los datos locales.
 */
public final class ConexionBD {

    private static final String ARCHIVO = "db.properties";
    private static HikariDataSource dataSource;

    private ConexionBD() {
    }

    public static synchronized Connection getConexion() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            dataSource = new HikariDataSource(crearConfig());
        }
        return dataSource.getConnection();
    }

    public static synchronized void cerrar() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    private static HikariConfig crearConfig() {
        Properties props = cargarPropiedades();
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(props.getProperty("db.url"));
        config.setUsername(props.getProperty("db.usuario"));
        config.setPassword(props.getProperty("db.password"));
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
