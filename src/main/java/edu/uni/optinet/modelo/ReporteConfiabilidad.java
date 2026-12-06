package edu.uni.optinet.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Reporte de MTTR, MTBF y disponibilidad de la red en un periodo (Módulo 6).
 * Los totales se calculan sobre todos los nodos activos; la lista de nodos
 * va ordenada de menor a mayor disponibilidad.
 */
public record ReporteConfiabilidad(
        LocalDate desde,
        LocalDate hasta,
        List<IndicadorNodo> nodos,
        int totalFallas,
        BigDecimal mttrHoras,
        BigDecimal mtbfHoras,
        BigDecimal disponibilidad,
        long nodosBajoMeta) {
}
