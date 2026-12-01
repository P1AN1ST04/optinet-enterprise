package edu.uni.optinet.datos;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import edu.uni.optinet.modelo.Cuadrilla;
import edu.uni.optinet.modelo.OrdenTrabajo;

/**
 * Acceso a datos de órdenes de trabajo.
 */
public interface OrdenTrabajoDAO {

    /**
     * Lista OT con filtros opcionales (null = sin filtro).
     *
     * @param estado       estado exacto
     * @param soloAbiertas excluye Cerradas y Canceladas
     * @param idCuadrilla  solo las de una cuadrilla (vista del técnico)
     */
    List<OrdenTrabajo> listar(String estado, boolean soloAbiertas, Integer idCuadrilla) throws SQLException;

    Optional<OrdenTrabajo> buscarPorId(int idOT) throws SQLException;

    /** Crea la OT con sp_CrearOrdenTrabajo y devuelve su Id. */
    int crear(OrdenTrabajo ot, int idUsuarioCrea) throws SQLException;

    void asignarCuadrilla(int idOT, int idCuadrilla) throws SQLException;

    void cambiarEstado(int idOT, String nuevoEstado) throws SQLException;

    /** Cierra la OT con sp_CerrarOrdenTrabajo (transacción). */
    void cerrar(int idOT, int idSupervisor, String diagnostico) throws SQLException;

    /** Id del nodo activo con ese código, si existe. */
    Optional<Integer> buscarIdNodoPorCodigo(String codigo) throws SQLException;

    List<Cuadrilla> listarCuadrillas() throws SQLException;
}
