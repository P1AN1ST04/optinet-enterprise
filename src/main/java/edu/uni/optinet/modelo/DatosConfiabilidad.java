package edu.uni.optinet.modelo;

/**
 * Datos crudos de un nodo en un periodo, leídos de dbo.fn_ConfiabilidadNodo.
 * A partir de ellos ReporteService calcula MTTR, MTBF y disponibilidad.
 *
 * @param fallas             OT correctivas creadas en el periodo
 * @param reparadas          OT correctivas cerradas en el periodo
 * @param minutosReparacion  duración total de las correctivas cerradas en el periodo
 * @param minutosFuera       tiempo con una OT correctiva abierta, recortado al periodo
 */
public record DatosConfiabilidad(
        String codigo,
        String nombre,
        String region,
        int fallas,
        int reparadas,
        long minutosReparacion,
        long minutosFuera) {
}
