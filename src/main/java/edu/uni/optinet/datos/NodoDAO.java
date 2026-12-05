package edu.uni.optinet.datos;

import java.sql.SQLException;
import java.util.List;

import edu.uni.optinet.modelo.Nodo;
import edu.uni.optinet.modelo.Region;

/**
 * Acceso a datos de nodos / estaciones base.
 */
public interface NodoDAO {

    /**
     * Lista los nodos activos (no dados de baja) que cumplen los filtros.
     * Cualquier filtro en null se ignora.
     */
    List<Nodo> listar(String texto, Integer idRegion, String tecnologia) throws SQLException;

    void insertar(Nodo nodo) throws SQLException;

    void actualizar(Nodo nodo) throws SQLException;

    /**
     * Baja lógica: el nodo deja de aparecer pero se conserva su historial.
     * La baja es condicional y atómica: no se aplica si el nodo tiene OT abiertas
     * (evita que se cree una OT entre la validación del servicio y el UPDATE).
     *
     * @return true si el nodo se dio de baja; false si tenía OT abiertas o ya estaba de baja
     */
    boolean darDeBaja(int idNodo) throws SQLException;

    /** true si existe otro nodo con el mismo código (excluyendo idNodoExcluido). */
    boolean existeCodigo(String codigo, int idNodoExcluido) throws SQLException;

    /** Cantidad de órdenes de trabajo abiertas del nodo. */
    int contarOrdenesAbiertas(int idNodo) throws SQLException;

    List<Region> listarRegiones() throws SQLException;
}
