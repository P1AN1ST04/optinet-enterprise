package edu.uni.optinet.datos;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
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
    private static final String SQL_CONTEXTO =
            "EXEC sp_set_session_context @key = N'usuario_app', @value = ?";

    private static HikariDataSource pool;
    private static volatile String usuarioApp;

    private ConexionBD() {
    }

    /**
     * Entrega una conexión del pool. Antes de entregarla fija en SQL Server el
     * usuario de la aplicación (SESSION_CONTEXT 'usuario_app'), que los
     * triggers de auditoría guardan en la tabla Auditoria.
     */
    public static Connection obtener() throws SQLException {
        Connection con = pool().getConnection();
        try (PreparedStatement ps = con.prepareStatement(SQL_CONTEXTO)) {
            if (usuarioApp == null) {
                ps.setNull(1, Types.NVARCHAR);
            } else {
                ps.setString(1, usuarioApp);
            }
            ps.execute();
        } catch (SQLException e) {
            con.close();
            throw e;
        }
        return con;
    }

    /** Lo llama la capa de servicio al iniciar y cerrar sesión. */
    public static void setUsuarioApp(String nombreUsuario) {
        usuarioApp = nombreUsuario;
    }

    private static synchronized HikariDataSource pool() {
        if (pool == null || pool.isClosed()) {
            pool = new HikariDataSource(crearConfiguracion());
        }
        return pool;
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
        // Si SQL Server no responde, avisar en 5 s en lugar de congelar la ventana 30 s
        config.setConnectionTimeout(5_000);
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
