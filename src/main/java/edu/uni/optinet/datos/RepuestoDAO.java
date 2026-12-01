package edu.uni.optinet.datos;

import java.sql.SQLException;
import java.util.List;

import edu.uni.optinet.modelo.MovimientoInventario;
import edu.uni.optinet.modelo.Repuesto;

/**
 * Acceso a datos del inventario de repuestos.
 */
public interface RepuestoDAO {

    /** Repuestos activos filtrados por texto (código o descripción) y familia; null = sin filtro. */
    List<Repuesto> listar(String texto, String familia) throws SQLException;

    /** Salida con sp_SalidaRepuesto (exige OT abierta y stock). Devuelve el stock restante. */
    int registrarSalida(int idRepuesto, int cantidad, int idOT, int idUsuario, String numeroSerie,
                        String numeroLote, String observacion) throws SQLException;

    /** Entrada con sp_EntradaRepuesto. Devuelve el nuevo stock. */
    int registrarEntrada(int idRepuesto, int cantidad, int idUsuario, String guiaRemision,
                         String numeroLote, String observacion) throws SQLException;

    /** Últimos movimientos de un repuesto (más recientes primero). */
    List<MovimientoInventario> listarMovimientos(int idRepuesto, int limite) throws SQLException;
}
