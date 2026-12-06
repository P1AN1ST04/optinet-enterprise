package edu.uni.optinet.modelo;

import java.math.BigDecimal;

/**
 * Indicadores de mantenimiento de un nodo en un periodo (Módulo 6).
 * MTTR y MTBF en horas; null cuando no hay datos para calcularlos.
 */
public record IndicadorNodo(
        String codigo,
        String nombre,
        String region,
        int fallas,
        BigDecimal mttrHoras,
        BigDecimal mtbfHoras,
        BigDecimal disponibilidad,
        boolean cumpleMeta) {
}
