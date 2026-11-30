package edu.uni.optinet.datos;

import java.sql.SQLException;
import java.util.Optional;

import edu.uni.optinet.modelo.EstadoCuenta;
import edu.uni.optinet.modelo.Usuario;

/**
 * Acceso a datos de usuarios y del log de accesos.
 */
public interface UsuarioDAO {

    /** Busca un usuario por su nombre de usuario (incluye el hash BCrypt). */
    Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario) throws SQLException;

    /**
     * Registra un intento de login con sp_RegistrarIntentoLogin: actualiza el
     * contador, bloquea al 3er fallo y escribe en LogAcceso.
     */
    EstadoCuenta registrarIntento(String nombreUsuario, boolean exitoso, String equipoCliente) throws SQLException;
}
