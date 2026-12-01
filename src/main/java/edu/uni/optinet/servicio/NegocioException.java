package edu.uni.optinet.servicio;

import java.sql.SQLException;

/**
 * Error de regla de negocio o de validación. Su mensaje es apto para
 * mostrarse al usuario (a diferencia de los errores técnicos).
 */
public class NegocioException extends Exception {

    private static final long serialVersionUID = 1L;

    /** Los procedimientos almacenados lanzan sus errores de negocio con THROW 50000+. */
    private static final int PRIMER_ERROR_NEGOCIO = 50000;

    public NegocioException(String mensaje) {
        super(mensaje);
    }

    /**
     * Si la SQLException viene de un THROW de negocio de un SP, la convierte en
     * NegocioException con su mensaje; si no, la vuelve a lanzar tal cual.
     */
    public static NegocioException desde(SQLException e) throws SQLException {
        if (e.getErrorCode() >= PRIMER_ERROR_NEGOCIO) {
            return new NegocioException(e.getMessage());
        }
        throw e;
    }
}
