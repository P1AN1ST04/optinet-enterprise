package edu.uni.optinet.servicio;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import edu.uni.optinet.datos.OrdenTrabajoDAO;
import edu.uni.optinet.modelo.Cuadrilla;
import edu.uni.optinet.modelo.EstadoSLA;
import edu.uni.optinet.modelo.OrdenTrabajo;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

/**
 * Reglas de negocio de órdenes de trabajo (Módulo 3).
 *
 * Flujo de estados:
 *   Pendiente → Asignada → En Proceso ⇄ En Espera de Materiales → Cerrada
 *   (cualquier estado abierto → Cancelada, solo supervisor o administrador)
 */
public class OrdenTrabajoService {

    private static final int MIN_TEXTO = 10;

    /** Transiciones permitidas con cambiarEstado (el cierre va por cerrar()). */
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            OrdenTrabajo.PENDIENTE, Set.of(OrdenTrabajo.CANCELADA),
            OrdenTrabajo.ASIGNADA, Set.of(OrdenTrabajo.EN_PROCESO, OrdenTrabajo.CANCELADA),
            OrdenTrabajo.EN_PROCESO, Set.of(OrdenTrabajo.EN_ESPERA, OrdenTrabajo.CANCELADA),
            OrdenTrabajo.EN_ESPERA, Set.of(OrdenTrabajo.EN_PROCESO, OrdenTrabajo.CANCELADA));

    private final OrdenTrabajoDAO dao;

    public OrdenTrabajoService(OrdenTrabajoDAO dao) {
        this.dao = dao;
    }

    /** El técnico solo ve las OT de su cuadrilla; los demás perfiles ven todas. */
    public List<OrdenTrabajo> listar(Usuario usuario, String estado, boolean soloAbiertas) throws SQLException {
        Integer cuadrilla = null;
        if (usuario.getRol() == Rol.TECNICO_CAMPO) {
            if (usuario.getIdCuadrilla() == null) {
                return List.of();
            }
            cuadrilla = usuario.getIdCuadrilla();
        }
        return dao.listar(estado, soloAbiertas, cuadrilla);
    }

    public List<Cuadrilla> listarCuadrillas() throws SQLException {
        return dao.listarCuadrillas();
    }

    public EstadoSLA estadoSLA(OrdenTrabajo ot) {
        return EstadoSLA.calcular(ot.getFechaCreacion(), ot.getFechaLimiteSLA(), ot.getFechaCierre(),
                LocalDateTime.now());
    }

    // ---- Permisos -------------------------------------------------------

    public boolean puedeCrear(Usuario u) {
        return tieneRol(u, Rol.ADMINISTRADOR, Rol.SUPERVISOR_MANTENIMIENTO, Rol.INGENIERO_NOC);
    }

    public boolean puedeGestionar(Usuario u) {
        return tieneRol(u, Rol.ADMINISTRADOR, Rol.SUPERVISOR_MANTENIMIENTO);
    }

    /** El técnico puede mover entre En Proceso y En Espera las OT de su cuadrilla. */
    public boolean puedeAvanzar(Usuario u, OrdenTrabajo ot) {
        if (puedeGestionar(u)) {
            return true;
        }
        return u != null && u.getRol() == Rol.TECNICO_CAMPO && u.getIdCuadrilla() != null
                && u.getIdCuadrilla().equals(ot.getIdCuadrilla());
    }

    // ---- Operaciones ----------------------------------------------------

    /** Crea la OT; el SLA lo calcula el procedimiento almacenado según la prioridad. */
    public int crear(String codigoNodo, String tipo, String prioridad, String descripcion, Cuadrilla cuadrilla,
                     Usuario usuario) throws NegocioException, SQLException {
        if (!puedeCrear(usuario)) {
            throw new NegocioException("Su perfil no puede crear órdenes de trabajo.");
        }
        if (codigoNodo == null || codigoNodo.isBlank()) {
            throw new NegocioException("Ingrese el código del nodo.");
        }
        validarCatalogo(tipo, OrdenTrabajo.TIPOS, "el tipo de mantenimiento");
        validarCatalogo(prioridad, OrdenTrabajo.PRIORIDADES, "la prioridad");
        validarTexto(descripcion, "La descripción");

        Integer idNodo = dao.buscarIdNodoPorCodigo(codigoNodo.trim().toUpperCase())
                .orElseThrow(() -> new NegocioException("No existe un nodo activo con el código " + codigoNodo.trim().toUpperCase() + "."));

        OrdenTrabajo ot = new OrdenTrabajo();
        ot.setIdNodo(idNodo);
        ot.setTipo(tipo);
        ot.setPrioridad(prioridad);
        ot.setDescripcion(descripcion.trim());
        ot.setIdCuadrilla(cuadrilla == null ? null : cuadrilla.idCuadrilla());
        try {
            return dao.crear(ot, usuario.getIdUsuario());
        } catch (SQLException e) {
            throw NegocioException.desde(e);
        }
    }

    public void asignarCuadrilla(OrdenTrabajo ot, Cuadrilla cuadrilla, Usuario usuario)
            throws NegocioException, SQLException {
        if (!puedeGestionar(usuario)) {
            throw new NegocioException("Solo el supervisor o el administrador asignan cuadrillas.");
        }
        validarAbierta(ot);
        if (cuadrilla == null) {
            throw new NegocioException("Seleccione una cuadrilla.");
        }
        dao.asignarCuadrilla(ot.getIdOT(), cuadrilla.idCuadrilla());
    }

    public void cambiarEstado(OrdenTrabajo ot, String nuevoEstado, Usuario usuario)
            throws NegocioException, SQLException {
        validarAbierta(ot);
        Set<String> permitidos = TRANSICIONES.getOrDefault(ot.getEstado(), Set.of());
        if (!permitidos.contains(nuevoEstado)) {
            throw new NegocioException("No se puede pasar de \"" + ot.getEstado() + "\" a \"" + nuevoEstado + "\".");
        }
        if (OrdenTrabajo.CANCELADA.equals(nuevoEstado) && !puedeGestionar(usuario)) {
            throw new NegocioException("Solo el supervisor o el administrador pueden cancelar una OT.");
        }
        if (!puedeAvanzar(usuario, ot)) {
            throw new NegocioException("Esta OT no pertenece a su cuadrilla.");
        }
        dao.cambiarEstado(ot.getIdOT(), nuevoEstado);
    }

    /** Cierre formal de la OT por el supervisor (sp_CerrarOrdenTrabajo, transaccional). */
    public void cerrar(OrdenTrabajo ot, String diagnostico, Usuario usuario) throws NegocioException, SQLException {
        if (!puedeGestionar(usuario)) {
            throw new NegocioException("Solo el supervisor o el administrador pueden cerrar una OT.");
        }
        validarAbierta(ot);
        validarTexto(diagnostico, "El diagnóstico");
        try {
            dao.cerrar(ot.getIdOT(), usuario.getIdUsuario(), diagnostico.trim());
        } catch (SQLException e) {
            throw NegocioException.desde(e);
        }
    }

    // ---- Validaciones ---------------------------------------------------

    private static void validarAbierta(OrdenTrabajo ot) throws NegocioException {
        if (ot == null) {
            throw new NegocioException("Seleccione una orden de trabajo.");
        }
        if (!ot.estaAbierta()) {
            throw new NegocioException("La orden " + ot.getCodigo() + " ya está " + ot.getEstado().toLowerCase() + ".");
        }
    }

    private static void validarTexto(String texto, String campo) throws NegocioException {
        if (texto == null || texto.trim().length() < MIN_TEXTO) {
            throw new NegocioException(campo + " debe tener al menos " + MIN_TEXTO + " caracteres.");
        }
    }

    private static void validarCatalogo(String valor, String[] permitidos, String campo) throws NegocioException {
        if (valor == null || Arrays.stream(permitidos).noneMatch(valor::equals)) {
            throw new NegocioException("Seleccione " + campo + ".");
        }
    }

    private static boolean tieneRol(Usuario u, Rol... roles) {
        return u != null && Arrays.asList(roles).contains(u.getRol());
    }
}
