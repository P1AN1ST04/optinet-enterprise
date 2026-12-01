package edu.uni.optinet.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.uni.optinet.datos.OrdenTrabajoDAO;
import edu.uni.optinet.modelo.Cuadrilla;
import edu.uni.optinet.modelo.OrdenTrabajo;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

@ExtendWith(MockitoExtension.class)
class OrdenTrabajoServiceTest {

    @Mock
    private OrdenTrabajoDAO dao;

    private OrdenTrabajoService servicio;
    private final Usuario supervisor = new Usuario(3, "supervisor01", "Ricardo Alarcón", Rol.SUPERVISOR_MANTENIMIENTO);
    private final Usuario noc = new Usuario(2, "noc01", "Lucía Paredes", Rol.INGENIERO_NOC);
    private final Usuario tecnico = new Usuario(4, "tecnico01", "Miguel Soto", Rol.TECNICO_CAMPO);
    private final Usuario almacen = new Usuario(6, "almacen01", "Rosa Villanueva", Rol.JEFE_ALMACEN);
    private final Cuadrilla alfa = new Cuadrilla(1, "Cuadrilla Alfa", "Lima");

    @BeforeEach
    void setUp() {
        servicio = new OrdenTrabajoService(dao);
        tecnico.setIdCuadrilla(1);
    }

    private OrdenTrabajo ot(String estado, Integer cuadrilla) {
        OrdenTrabajo ot = new OrdenTrabajo();
        ot.setIdOT(50);
        ot.setCodigo("OT-000050");
        ot.setEstado(estado);
        ot.setIdCuadrilla(cuadrilla);
        return ot;
    }

    @Test
    @DisplayName("El NOC crea una OT correctiva: busca el nodo y llama al SP")
    void crearOT() throws Exception {
        when(dao.buscarIdNodoPorCodigo("EB-LIM-001")).thenReturn(Optional.of(1));
        when(dao.crear(any(), eq(2))).thenReturn(99);

        int id = servicio.crear("eb-lim-001", "Correctivo", "P1", "Caída de portadora LTE sector 2", alfa, noc);

        assertEquals(99, id);
        ArgumentCaptor<OrdenTrabajo> captor = ArgumentCaptor.forClass(OrdenTrabajo.class);
        verify(dao).crear(captor.capture(), eq(2));
        assertEquals(1, captor.getValue().getIdNodo());
        assertEquals(1, captor.getValue().getIdCuadrilla());
        assertEquals("P1", captor.getValue().getPrioridad());
    }

    @Test
    @DisplayName("Nodo inexistente: no se crea la OT")
    void crearConNodoInexistente() throws Exception {
        when(dao.buscarIdNodoPorCodigo("EB-XXX-999")).thenReturn(Optional.empty());
        assertThrows(NegocioException.class,
                () -> servicio.crear("EB-XXX-999", "Correctivo", "P2", "Descripción de prueba", null, supervisor));
        verify(dao, never()).crear(any(), anyInt());
    }

    @Test
    @DisplayName("Descripción muy corta o prioridad inválida")
    void validacionesCrear() throws Exception {
        assertThrows(NegocioException.class,
                () -> servicio.crear("EB-LIM-001", "Correctivo", "P1", "corta", null, supervisor));
        assertThrows(NegocioException.class,
                () -> servicio.crear("EB-LIM-001", "Correctivo", "P9", "Descripción de prueba", null, supervisor));
        verify(dao, never()).crear(any(), anyInt());
    }

    @Test
    @DisplayName("El Técnico y el Jefe de Almacén no crean OT")
    void permisosCrear() {
        assertThrows(NegocioException.class,
                () -> servicio.crear("EB-LIM-001", "Correctivo", "P1", "Descripción de prueba", null, tecnico));
        assertThrows(NegocioException.class,
                () -> servicio.crear("EB-LIM-001", "Correctivo", "P1", "Descripción de prueba", null, almacen));
    }

    @Test
    @DisplayName("El técnico solo ve las OT de su cuadrilla")
    void tecnicoVeSuCuadrilla() throws Exception {
        when(dao.listar(null, true, 1)).thenReturn(List.of(ot(OrdenTrabajo.ASIGNADA, 1)));

        assertEquals(1, servicio.listar(tecnico, null, true).size());
        verify(dao).listar(null, true, 1);
    }

    @Test
    @DisplayName("Técnico sin cuadrilla: no ve ninguna OT")
    void tecnicoSinCuadrilla() throws Exception {
        tecnico.setIdCuadrilla(null);
        assertTrue(servicio.listar(tecnico, null, true).isEmpty());
        verify(dao, never()).listar(any(), anyBoolean(), any());
    }

    @Test
    @DisplayName("El supervisor ve todas las OT")
    void supervisorVeTodas() throws Exception {
        servicio.listar(supervisor, OrdenTrabajo.EN_PROCESO, false);
        verify(dao).listar(eq(OrdenTrabajo.EN_PROCESO), eq(false), isNull());
    }

    @Test
    @DisplayName("Flujo válido: Asignada → En Proceso → En Espera → En Proceso")
    void transicionesValidas() throws Exception {
        servicio.cambiarEstado(ot(OrdenTrabajo.ASIGNADA, 1), OrdenTrabajo.EN_PROCESO, tecnico);
        servicio.cambiarEstado(ot(OrdenTrabajo.EN_PROCESO, 1), OrdenTrabajo.EN_ESPERA, tecnico);
        servicio.cambiarEstado(ot(OrdenTrabajo.EN_ESPERA, 1), OrdenTrabajo.EN_PROCESO, tecnico);
        verify(dao, org.mockito.Mockito.times(2)).cambiarEstado(50, OrdenTrabajo.EN_PROCESO);
        verify(dao).cambiarEstado(50, OrdenTrabajo.EN_ESPERA);
    }

    @Test
    @DisplayName("Transición inválida: Pendiente → En Proceso sin cuadrilla")
    void transicionInvalida() throws Exception {
        assertThrows(NegocioException.class,
                () -> servicio.cambiarEstado(ot(OrdenTrabajo.PENDIENTE, null), OrdenTrabajo.EN_PROCESO, supervisor));
        verify(dao, never()).cambiarEstado(anyInt(), anyString());
    }

    @Test
    @DisplayName("El técnico no mueve OT de otra cuadrilla ni cancela")
    void tecnicoRestringido() throws Exception {
        assertThrows(NegocioException.class,
                () -> servicio.cambiarEstado(ot(OrdenTrabajo.ASIGNADA, 2), OrdenTrabajo.EN_PROCESO, tecnico));
        assertThrows(NegocioException.class,
                () -> servicio.cambiarEstado(ot(OrdenTrabajo.ASIGNADA, 1), OrdenTrabajo.CANCELADA, tecnico));
        verify(dao, never()).cambiarEstado(anyInt(), anyString());
    }

    @Test
    @DisplayName("Una OT cerrada no cambia de estado")
    void otCerradaNoCambia() {
        assertThrows(NegocioException.class,
                () -> servicio.cambiarEstado(ot(OrdenTrabajo.CERRADA, 1), OrdenTrabajo.EN_PROCESO, supervisor));
    }

    @Test
    @DisplayName("Cierre por el supervisor con diagnóstico")
    void cerrarOT() throws Exception {
        servicio.cerrar(ot(OrdenTrabajo.EN_PROCESO, 1), "  Se reemplazó la RRU del sector 2  ", supervisor);
        verify(dao).cerrar(50, 3, "Se reemplazó la RRU del sector 2");
    }

    @Test
    @DisplayName("Cierre sin diagnóstico o por un técnico: rechazado")
    void cerrarInvalido() throws Exception {
        assertThrows(NegocioException.class, () -> servicio.cerrar(ot(OrdenTrabajo.EN_PROCESO, 1), "", supervisor));
        assertThrows(NegocioException.class,
                () -> servicio.cerrar(ot(OrdenTrabajo.EN_PROCESO, 1), "Se reemplazó la RRU", tecnico));
        verify(dao, never()).cerrar(anyInt(), anyInt(), anyString());
    }

    @Test
    @DisplayName("Error de negocio del SP (THROW 50033) se muestra al usuario")
    void errorDelProcedimiento() throws Exception {
        org.mockito.Mockito.doThrow(new SQLException("La orden de trabajo ya está cerrada o cancelada.", "S0001", 50033))
                .when(dao).cerrar(50, 3, "Se reemplazó la RRU del sector 2");

        NegocioException e = assertThrows(NegocioException.class,
                () -> servicio.cerrar(ot(OrdenTrabajo.EN_PROCESO, 1), "Se reemplazó la RRU del sector 2", supervisor));
        assertEquals("La orden de trabajo ya está cerrada o cancelada.", e.getMessage());
    }

    @Test
    @DisplayName("Error técnico de BD se propaga como SQLException")
    void errorTecnico() throws Exception {
        org.mockito.Mockito.doThrow(new SQLException("Connection reset", "08S01", 0))
                .when(dao).cerrar(50, 3, "Se reemplazó la RRU del sector 2");

        assertThrows(SQLException.class,
                () -> servicio.cerrar(ot(OrdenTrabajo.EN_PROCESO, 1), "Se reemplazó la RRU del sector 2", supervisor));
    }

    @Test
    @DisplayName("Asignar cuadrilla: solo supervisor o administrador")
    void asignarCuadrilla() throws Exception {
        servicio.asignarCuadrilla(ot(OrdenTrabajo.PENDIENTE, null), alfa, supervisor);
        verify(dao).asignarCuadrilla(50, 1);
        assertThrows(NegocioException.class,
                () -> servicio.asignarCuadrilla(ot(OrdenTrabajo.PENDIENTE, null), alfa, noc));
    }
}
