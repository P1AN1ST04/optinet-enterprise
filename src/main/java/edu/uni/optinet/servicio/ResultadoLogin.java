package edu.uni.optinet.servicio;

import edu.uni.optinet.modelo.Usuario;

/**
 * Resultado de un intento de inicio de sesión.
 *
 * @param tipo    qué pasó
 * @param usuario el usuario autenticado (solo cuando tipo es EXITOSO)
 * @param mensaje texto para mostrar en la vista
 */
public record ResultadoLogin(Tipo tipo, Usuario usuario, String mensaje) {

    public enum Tipo { EXITOSO, CREDENCIALES_INVALIDAS, BLOQUEADO, DATOS_INCOMPLETOS }

    /** Mismo mensaje si el usuario no existe o si la contraseña falla (semana 12). */
    public static final String MSG_INVALIDO = "Usuario o contraseña incorrectos.";
    public static final String MSG_BLOQUEADO =
            "Cuenta bloqueada por 3 intentos fallidos. Contacte al administrador.";
    public static final String MSG_INCOMPLETO = "Ingrese usuario y contraseña.";

    public static ResultadoLogin exitoso(Usuario usuario) {
        return new ResultadoLogin(Tipo.EXITOSO, usuario, "Bienvenido, " + usuario.getNombreCompleto());
    }

    public static ResultadoLogin invalido() {
        return new ResultadoLogin(Tipo.CREDENCIALES_INVALIDAS, null, MSG_INVALIDO);
    }

    public static ResultadoLogin bloqueado() {
        return new ResultadoLogin(Tipo.BLOQUEADO, null, MSG_BLOQUEADO);
    }

    public static ResultadoLogin incompleto() {
        return new ResultadoLogin(Tipo.DATOS_INCOMPLETOS, null, MSG_INCOMPLETO);
    }

    public boolean esExitoso() {
        return tipo == Tipo.EXITOSO;
    }
}
