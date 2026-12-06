package edu.uni.optinet.datos;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import edu.uni.optinet.modelo.DatosConfiabilidad;

/**
 * Consultas para los reportes de mantenimiento (Módulo 6).
 */
public interface ReporteDAO {

    /** Datos de cada nodo activo en el periodo [desde, hasta), con dbo.fn_ConfiabilidadNodo. */
    List<DatosConfiabilidad> datosConfiabilidad(LocalDateTime desde, LocalDateTime hasta) throws SQLException;
}
