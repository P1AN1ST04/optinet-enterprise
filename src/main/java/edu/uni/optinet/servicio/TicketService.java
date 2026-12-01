package edu.uni.optinet.servicio;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import edu.uni.optinet.datos.OrdenTrabajoDAO;
import edu.uni.optinet.datos.TicketDAO;
import edu.uni.optinet.modelo.Cuadrilla;
import edu.uni.optinet.modelo.EstadoSLA;
import edu.uni.optinet.modelo.OrdenTrabajo;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Ticket;
import edu.uni.optinet.modelo.Usuario;

/**
 * Reglas de la mesa de ayuda del NOC (Módulo 5): tickets P1-P4 con SLA,
 * escalamiento y generación de la OT correctiva.
 */
public class TicketService {

    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            Ticket.ABIERTO, Set.of(Ticket.EN_ATENCION, Ticket.ESCALADO, Ticket.RESUELTO),
            Ticket.EN_ATENCION, Set.of(Ticket.ESCALADO, Ticket.RESUELTO),
            Ticket.ESCALADO, Set.of(Ticket.EN_ATENCION, Ticket.RESUELTO),
            Ticket.RESUELTO, Set.of(Ticket.CERRADO, Ticket.EN_ATENCION));

    private final TicketDAO ticketDAO;
    private final OrdenTrabajoDAO ordenTrabajoDAO;

    public TicketService(TicketDAO ticketDAO, OrdenTrabajoDAO ordenTrabajoDAO) {
        this.ticketDAO = ticketDAO;
        this.ordenTrabajoDAO = ordenTrabajoDAO;
    }

    public List<Ticket> listar(String severidad, boolean soloAbiertos) throws SQLException {
        return ticketDAO.listar(severidad, soloAbiertos);
    }

    public List<Cuadrilla> listarCuadrillas() throws SQLException {
        return ordenTrabajoDAO.listarCuadrillas();
    }

    public EstadoSLA estadoSLA(Ticket t) {
        return EstadoSLA.calcular(t.getFechaApertura(), t.getFechaVencimientoSLA(), t.getFechaCierre(),
                LocalDateTime.now());
    }

    public boolean puedeOperar(Usuario u) {
        return u != null && (u.getRol() == Rol.ADMINISTRADOR || u.getRol() == Rol.INGENIERO_NOC
                || u.getRol() == Rol.SUPERVISOR_MANTENIMIENTO);
    }

    public int registrar(String codigoNodo, String titulo, String descripcion, String severidad, Usuario usuario)
            throws NegocioException, SQLException {
        validarPermiso(usuario);
        if (codigoNodo == null || codigoNodo.isBlank()) {
            throw new NegocioException("Ingrese el código del nodo afectado.");
        }
        if (titulo == null || titulo.trim().length() < 5) {
            throw new NegocioException("El título debe tener al menos 5 caracteres.");
        }
        if (severidad == null || Arrays.stream(Ticket.SEVERIDADES).noneMatch(severidad::equals)) {
            throw new NegocioException("Seleccione la severidad (P1 a P4).");
        }
        String codigo = codigoNodo.trim().toUpperCase();
        int idNodo = ordenTrabajoDAO.buscarIdNodoPorCodigo(codigo)
                .orElseThrow(() -> new NegocioException("No existe un nodo activo con el código " + codigo + "."));
        try {
            return ticketDAO.registrar(idNodo, titulo.trim(),
                    descripcion == null || descripcion.isBlank() ? null : descripcion.trim(), severidad,
                    usuario.getIdUsuario());
        } catch (SQLException e) {
            throw NegocioException.desde(e);
        }
    }

    public void cambiarEstado(Ticket t, String nuevoEstado, Usuario usuario) throws NegocioException, SQLException {
        validarPermiso(usuario);
        if (t == null) {
            throw new NegocioException("Seleccione un ticket.");
        }
        if (!TRANSICIONES.getOrDefault(t.getEstado(), Set.of()).contains(nuevoEstado)) {
            throw new NegocioException("No se puede pasar de \"" + t.getEstado() + "\" a \"" + nuevoEstado + "\".");
        }
        ticketDAO.cambiarEstado(t.getIdTicket(), nuevoEstado);
    }

    /**
     * Despacho: genera la OT correctiva del ticket con la misma prioridad que su
     * severidad. El SP pone el ticket "En Atención" y el nodo "En Mantenimiento".
     */
    public int generarOrden(Ticket t, Cuadrilla cuadrilla, Usuario usuario) throws NegocioException, SQLException {
        validarPermiso(usuario);
        if (t == null) {
            throw new NegocioException("Seleccione un ticket.");
        }
        if (!t.estaAbierto()) {
            throw new NegocioException("El ticket ya está " + t.getEstado().toLowerCase() + ".");
        }
        OrdenTrabajo ot = new OrdenTrabajo();
        ot.setIdNodo(t.getIdNodo());
        ot.setIdTicket(t.getIdTicket());
        ot.setTipo("Correctivo");
        ot.setPrioridad(t.getSeveridad());
        ot.setDescripcion(t.getCodigo() + ": " + t.getTitulo());
        ot.setIdCuadrilla(cuadrilla == null ? null : cuadrilla.idCuadrilla());
        try {
            return ordenTrabajoDAO.crear(ot, usuario.getIdUsuario());
        } catch (SQLException e) {
            throw NegocioException.desde(e);
        }
    }

    private void validarPermiso(Usuario u) throws NegocioException {
        if (!puedeOperar(u)) {
            throw new NegocioException("Su perfil no puede gestionar tickets.");
        }
    }
}
