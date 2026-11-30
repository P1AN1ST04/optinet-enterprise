package edu.uni.optinet.servicio;

import java.sql.SQLException;
import java.util.Optional;

import org.mindrot.jbcrypt.BCrypt;

import edu.uni.optinet.datos.UsuarioDAO;
import edu.uni.optinet.modelo.EstadoCuenta;
import edu.uni.optinet.modelo.Usuario;

/**
 * Reglas de autenticación (Módulo 1):
 *  - La contraseña se verifica con BCrypt (costo 12); nunca se compara en texto plano.
 *  - Al 3er intento fallido la cuenta se bloquea (lo hace sp_RegistrarIntentoLogin).
 *  - Cada intento queda registrado en LogAcceso.
 *  - El mensaje de error es el mismo si el usuario no existe o si la contraseña falla.
 */
public class AuthService {

    public static final int COSTO_BCRYPT = 12;

    /** Hash ficticio para que un usuario inexistente tarde lo mismo que uno real. */
    private static final String HASH_FICTICIO =
            "$2a$12$uOf.T1/Ao7eCtfRFXLUzvOY6JPGulfezoW4hv4cX90M48e7YosMkG";

    private final UsuarioDAO usuarioDAO;
    private final String equipoCliente;

    public AuthService(UsuarioDAO usuarioDAO) {
        this(usuarioDAO, nombreEquipo());
    }

    AuthService(UsuarioDAO usuarioDAO, String equipoCliente) {
        this.usuarioDAO = usuarioDAO;
        this.equipoCliente = equipoCliente;
    }

    public ResultadoLogin autenticar(String nombreUsuario, String clave) throws SQLException {
        if (nombreUsuario == null || nombreUsuario.isBlank() || clave == null || clave.isEmpty()) {
            return ResultadoLogin.incompleto();
        }
        String usuarioLimpio = nombreUsuario.trim();
        Optional<Usuario> encontrado = usuarioDAO.buscarPorNombreUsuario(usuarioLimpio);

        if (encontrado.isEmpty() || !encontrado.get().isActivo()) {
            verificarClave(clave, HASH_FICTICIO);
            usuarioDAO.registrarIntento(usuarioLimpio, false, equipoCliente);
            return ResultadoLogin.invalido();
        }

        Usuario usuario = encontrado.get();
        if (usuario.isBloqueado()) {
            usuarioDAO.registrarIntento(usuarioLimpio, false, equipoCliente);
            return ResultadoLogin.bloqueado();
        }

        boolean claveCorrecta = verificarClave(clave, usuario.getPasswordHash());
        EstadoCuenta estado = usuarioDAO.registrarIntento(usuarioLimpio, claveCorrecta, equipoCliente);

        if (claveCorrecta) {
            Sesion.iniciar(usuario);
            return ResultadoLogin.exitoso(usuario);
        }
        return estado.bloqueado() ? ResultadoLogin.bloqueado() : ResultadoLogin.invalido();
    }

    public void cerrarSesion() {
        Sesion.cerrar();
    }

    /** Genera el hash BCrypt de una contraseña nueva. */
    public static String generarHash(String clave) {
        return BCrypt.hashpw(clave, BCrypt.gensalt(COSTO_BCRYPT));
    }

    private static boolean verificarClave(String clave, String hash) {
        try {
            return hash != null && BCrypt.checkpw(clave, hash);
        } catch (IllegalArgumentException e) {
            return false; // hash con formato inválido
        }
    }

    private static String nombreEquipo() {
        String equipo = System.getenv("COMPUTERNAME");
        if (equipo == null) {
            equipo = System.getenv("HOSTNAME");
        }
        return equipo == null ? "desconocido" : equipo;
    }
}
