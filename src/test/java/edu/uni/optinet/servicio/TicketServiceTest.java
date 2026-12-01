package edu.uni.optinet.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.uni.optinet.datos.AuditoriaDAO;
import edu.uni.optinet.datos.OrdenTrabajoDAO;
import edu.uni.optinet.datos.TicketDAO;
import edu.uni.optinet.modelo.Cuadrilla;
import edu.uni.optinet.modelo.OrdenTrabajo;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Ticket;
import edu.uni.optinet.modelo.Usuario;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private TicketDAO ticketDAO;
    @Mock private OrdenTrabajoDAO ordenTrabajoDAO;
    @Mock private AuditoriaDAO auditoriaDAO;

    private TicketService servicio;
    private final Usuario noc = new Usuario(2, "noc01", "Lucía Paredes", Rol.INGENIERO_NOC);
    private final Usuario tecnico = new Usuario(4, "tecnico01", "Miguel Soto", Rol.TECNICO_CAMPO);
    private final Usuario admin = new Usuario(1, "admin", "Carlos Mendoza", Rol.ADMINISTRADOR);

    @BeforeEach
    void setUp() {
        servicio = new TicketService(ticketDAO, ordenTrabajoDAO);
    }

    private Ticket ticket(String estado) {
        Ticket t = new Ticket();
        t.setIdTicket(70);
        t.setCodigo("TCK-000070");
        t.setIdNodo(12);
        t.setTitulo("Caída de portadora LTE");
        t.setSeveridad("P1");
        t.setEstado(estado);
        return t;
    }

    @Test
    @DisplayName("El NOC registra un ticket: valida el nodo y llama al SP")
    void registrar() throws Exception {
        when(ordenTrabajoDAO.buscarIdNodoPorCodigo("EB-LIM-012")).thenReturn(Optional.of(12));
        when(ticketDAO.registrar(12, "Caída de portadora LTE", null, "P1", 2)).thenReturn(71);

        assertEquals(71, servicio.registrar("eb-lim-012", " Caída de portadora LTE ", "  ", "P1", noc));
    }

    @Test
    @DisplayName("Ticket con severidad inválida o nodo inexistente: rechazado")
    void registrarInvalido() throws Exception {
        assertThrows(NegocioException.class, () -> servicio.registrar("EB-LIM-012", "Caída LTE", null, "P7", noc));
        when(ordenTrabajoDAO.buscarIdNodoPorCodigo("EB-ZZZ-001")).thenReturn(Optional.empty());
        assertThrows(NegocioException.class, () -> servicio.registrar("EB-ZZZ-001", "Caída LTE", null, "P2", noc));
        verify(ticketDAO, never()).registrar(anyInt(), anyString(), any(), anyString(), anyInt());
    }

    @Test
    @DisplayName("El técnico de campo no gestiona tickets")
    void tecnicoNoOpera() {
        assertThrows(NegocioException.class, () -> servicio.registrar("EB-LIM-012", "Caída LTE", null, "P1", tecnico));
        assertThrows(NegocioException.class, () -> servicio.cambiarEstado(ticket(Ticket.ABIERTO), Ticket.EN_ATENCION, tecnico));
    }

    @Test
    @DisplayName("Flujo de estados: Abierto → Escalado → Resuelto → Cerrado")
    void flujoEstados() throws Exception {
        servicio.cambiarEstado(ticket(Ticket.ABIERTO), Ticket.ESCALADO, noc);
        servicio.cambiarEstado(ticket(Ticket.ESCALADO), Ticket.RESUELTO, noc);
        servicio.cambiarEstado(ticket(Ticket.RESUELTO), Ticket.CERRADO, noc);
        verify(ticketDAO).cambiarEstado(70, Ticket.ESCALADO);
        verify(ticketDAO).cambiarEstado(70, Ticket.RESUELTO);
        verify(ticketDAO).cambiarEstado(70, Ticket.CERRADO);
    }

    @Test
    @DisplayName("No se cierra un ticket sin resolverlo antes")
    void cerrarSinResolver() throws Exception {
        assertThrows(NegocioException.class, () -> servicio.cambiarEstado(ticket(Ticket.ABIERTO), Ticket.CERRADO, noc));
        verify(ticketDAO, never()).cambiarEstado(anyInt(), anyString());
    }

    @Test
    @DisplayName("Generar OT desde un ticket: correctiva, misma prioridad y vinculada al ticket")
    void generarOrden() throws Exception {
        when(ordenTrabajoDAO.crear(any(), eq(2))).thenReturn(101);

        assertEquals(101, servicio.generarOrden(ticket(Ticket.ABIERTO), new Cuadrilla(1, "Cuadrilla Alfa", "Lima"), noc));

        ArgumentCaptor<OrdenTrabajo> captor = ArgumentCaptor.forClass(OrdenTrabajo.class);
        verify(ordenTrabajoDAO).crear(captor.capture(), eq(2));
        OrdenTrabajo ot = captor.getValue();
        assertEquals("Correctivo", ot.getTipo());
        assertEquals("P1", ot.getPrioridad());
        assertEquals(70, ot.getIdTicket());
        assertEquals(12, ot.getIdNodo());
        assertEquals(1, ot.getIdCuadrilla());
    }

    @Test
    @DisplayName("No se genera OT de un ticket resuelto")
    void generarOrdenTicketResuelto() throws Exception {
        assertThrows(NegocioException.class, () -> servicio.generarOrden(ticket(Ticket.RESUELTO), null, noc));
        verify(ordenTrabajoDAO, never()).crear(any(), anyInt());
    }

    @Test
    @DisplayName("Auditoría: solo el Administrador")
    void auditoriaSoloAdmin() throws Exception {
        AuditoriaService auditoria = new AuditoriaService(auditoriaDAO);
        assertThrows(NegocioException.class, () -> auditoria.listar(null, noc));
        auditoria.listar("Nodo", admin);
        verify(auditoriaDAO).listar(eq("Nodo"), anyInt());
    }

    @Test
    @DisplayName("Desbloquear cuenta: solo el Administrador y con usuario seleccionado")
    void desbloquear() throws Exception {
        AuditoriaService auditoria = new AuditoriaService(auditoriaDAO);
        Usuario bloqueado = new Usuario(7, "bloqueado01", "Pedro Castillo", Rol.TECNICO_CAMPO);

        assertThrows(NegocioException.class, () -> auditoria.desbloquear(bloqueado, noc));
        assertThrows(NegocioException.class, () -> auditoria.desbloquear(null, admin));
        auditoria.desbloquear(bloqueado, admin);
        verify(auditoriaDAO).desbloquear(7);
        verify(auditoriaDAO, never()).listar(isNull(), anyInt());
    }
}
