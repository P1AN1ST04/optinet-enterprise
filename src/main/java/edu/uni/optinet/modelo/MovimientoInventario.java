package edu.uni.optinet.modelo;

import java.time.LocalDateTime;

/**
 * Entrada o salida de repuestos (tabla MovimientoInventario), para el historial.
 */
public record MovimientoInventario(
        LocalDateTime fecha,
        String tipo,
        int cantidad,
        String codigoOT,
        String numeroSerie,
        String numeroLote,
        String guiaRemision,
        String usuario,
        String observacion) {

    public static final String ENTRADA = "Entrada";
    public static final String SALIDA = "Salida";

    /** Referencia del movimiento: la OT en salidas, la guía en entradas. */
    public String referencia() {
        if (codigoOT != null) {
            return codigoOT;
        }
        return guiaRemision == null ? "" : guiaRemision;
    }
}
