package edu.uni.optinet.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.uni.optinet.datos.OrdenTrabajoDAO;
import edu.uni.optinet.datos.RepuestoDAO;
import edu.uni.optinet.modelo.OrdenTrabajo;
import edu.uni.optinet.modelo.Repuesto;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

@ExtendWith(MockitoExtension.class)
class InventarioServiceTest {

    @Mock private RepuestoDAO repuestoDAO;
    @Mock private OrdenTrabajoDAO ordenTrabajoDAO;

    private InventarioService servicio;
    private final Usuario almacen = new Usuario(6, "almacen01", "Rosa Villanueva", Rol.JEFE_ALMACEN);
    private final Usuario supervisor = new Usuario(3, "supervisor01", "Ricardo Alarcón", Rol.SUPERVISOR_MANTENIMIENTO);
    private Repuesto rru;
    private OrdenTrabajo otAbierta;

    @BeforeEach
    void setUp() {
        servicio = new InventarioService(repuestoDAO, ordenTrabajoDAO);
        rru = new Repuesto();
        rru.setIdRepuesto(4);
        rru.setCodigoParte("RRU-B28-700");
        rru.setUnidadMedida("und");
        rru.setStockActual(3);
        rru.setStockMinimo(5);
        rru.setPuntoReorden(8);
        otAbierta = new OrdenTrabajo();
        otAbierta.setIdOT(61);
        otAbierta.setCodigo("OT-000061");
        otAbierta.setEstado(OrdenTrabajo.EN_PROCESO);
    }

    @Test
    @DisplayName("Salida válida con OT abierta: llama al SP de salida")
    void salidaConOT() throws Exception {
        when(repuestoDAO.registrarSalida(4, 1, 61, 6, "SN123", null, null)).thenReturn(2);

        int stock = servicio.registrarSalida(rru, " 1 ", otAbierta, "SN123", "", "  ", almacen);

        assertEquals(2, stock);
    }

    @Test
    @DisplayName("Salida sin OT: rechazada (regla principal del módulo)")
    void salidaSinOT() throws Exception {
        NegocioException e = assertThrows(NegocioException.class,
                () -> servicio.registrarSalida(rru, "1", null, null, null, null, almacen));
        assertTrue(e.getMessage().contains("orden de trabajo"));
        verify(repuestoDAO, never()).registrarSalida(anyInt(), anyInt(), anyInt(), anyInt(), any(), any(), any());
    }

    @Test
    @DisplayName("Salida con OT cerrada: rechazada")
    void salidaConOTCerrada() {
        otAbierta.setEstado(OrdenTrabajo.CERRADA);
        assertThrows(NegocioException.class,
                () -> servicio.registrarSalida(rru, "1", otAbierta, null, null, null, almacen));
    }

    @Test
    @DisplayName("Salida mayor que el stock: rechazada")
    void stockInsuficiente() {
        NegocioException e = assertThrows(NegocioException.class,
                () -> servicio.registrarSalida(rru, "5", otAbierta, null, null, null, almacen));
        assertTrue(e.getMessage().contains("Stock insuficiente"));
    }

    @Test
    @DisplayName("Cantidades inválidas")
    void cantidadInvalida() {
        assertThrows(NegocioException.class, () -> InventarioService.leerCantidad("0"));
        assertThrows(NegocioException.class, () -> InventarioService.leerCantidad("-2"));
        assertThrows(NegocioException.class, () -> InventarioService.leerCantidad("dos"));
        assertThrows(NegocioException.class, () -> InventarioService.leerCantidad("1.5"));
        assertThrows(NegocioException.class, () -> InventarioService.leerCantidad(null));
    }

    @Test
    @DisplayName("El supervisor solo consulta: no registra movimientos")
    void supervisorNoRegistra() {
        assertThrows(NegocioException.class,
                () -> servicio.registrarSalida(rru, "1", otAbierta, null, null, null, supervisor));
        assertThrows(NegocioException.class,
                () -> servicio.registrarEntrada(rru, "10", "GR-1", null, null, supervisor));
    }

    @Test
    @DisplayName("Entrada válida con guía de remisión")
    void entrada() throws Exception {
        when(repuestoDAO.registrarEntrada(4, 10, 6, "GR-55555", "L2026-01", null)).thenReturn(13);

        assertEquals(13, servicio.registrarEntrada(rru, "10", " GR-55555 ", "L2026-01", null, almacen));
    }

    @Test
    @DisplayName("Entrada sin guía de remisión: rechazada")
    void entradaSinGuia() throws Exception {
        assertThrows(NegocioException.class, () -> servicio.registrarEntrada(rru, "10", " ", null, null, almacen));
        verify(repuestoDAO, never()).registrarEntrada(anyInt(), anyInt(), anyInt(), any(), any(), isNull());
    }

    @Test
    @DisplayName("Si el SP rechaza la salida (stock cambió), el mensaje llega al usuario")
    void errorDelSP() throws Exception {
        doThrow(new SQLException("Stock insuficiente para la salida solicitada.", "S0001", 50044))
                .when(repuestoDAO).registrarSalida(4, 2, 61, 6, null, null, null);

        NegocioException e = assertThrows(NegocioException.class,
                () -> servicio.registrarSalida(rru, "2", otAbierta, null, null, null, almacen));
        assertEquals("Stock insuficiente para la salida solicitada.", e.getMessage());
    }

    @Test
    @DisplayName("Alertas de reposición según stock mínimo y punto de reorden")
    void alertas() {
        assertEquals(Repuesto.ALERTA_STOCK_BAJO, rru.getAlerta());
        rru.setStockActual(6);
        assertEquals(Repuesto.ALERTA_REORDEN, rru.getAlerta());
        rru.setStockActual(20);
        assertEquals(Repuesto.ALERTA_NORMAL, rru.getAlerta());
    }
}
