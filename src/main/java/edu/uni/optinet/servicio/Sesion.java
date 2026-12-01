package edu.uni.optinet.servicio;

import java.util.Optional;

import edu.uni.optinet.datos.ConexionBD;
import edu.uni.optinet.modelo.Modulo;
import edu.uni.optinet.modelo.Usuario;

/**
 * Usuario que inició sesión en la aplicación.
 */
public final class Sesion {

    private static Usuario usuarioActual;

    private Sesion() {
    }

    static void iniciar(Usuario usuario) {
        usuarioActual = usuario;
        ConexionBD.setUsuarioApp(usuario.getNombreUsuario());
    }

    public static void cerrar() {
        usuarioActual = null;
        ConexionBD.setUsuarioApp(null);
    }

    public static Optional<Usuario> usuario() {
        return Optional.ofNullable(usuarioActual);
    }

    /** Usuario actual; lanza excepción si no hay sesión iniciada. */
    public static Usuario usuarioRequerido() {
        if (usuarioActual == null) {
            throw new IllegalStateException("No hay una sesión iniciada.");
        }
        return usuarioActual;
    }

    public static boolean puedeAcceder(Modulo modulo) {
        return usuarioActual != null && modulo.permitidoPara(usuarioActual.getRol());
    }
}
