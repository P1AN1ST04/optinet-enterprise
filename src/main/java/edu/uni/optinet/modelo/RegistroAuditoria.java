package edu.uni.optinet.modelo;

import java.time.LocalDateTime;

/**
 * Fila de la tabla Auditoria (la llenan los triggers INSERT/UPDATE/DELETE).
 */
public record RegistroAuditoria(
        LocalDateTime fecha,
        String tabla,
        String operacion,
        String idRegistro,
        String usuarioApp,
        String usuarioBD,
        String valoresAnteriores,
        String valoresNuevos) {

    /** Usuario de la aplicación si se conoce; si no, el login de SQL Server. */
    public String usuario() {
        return usuarioApp != null ? usuarioApp : usuarioBD;
    }
}
