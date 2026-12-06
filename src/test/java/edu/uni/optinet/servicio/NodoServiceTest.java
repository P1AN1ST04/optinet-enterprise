package edu.uni.optinet.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.uni.optinet.datos.NodoDAO;
import edu.uni.optinet.modelo.Nodo;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

@ExtendWith(MockitoExtension.class)
class NodoServiceTest {

    @Mock
    private NodoDAO nodoDAO;

    private NodoService servicio;
    private final Usuario supervisor = new Usuario(3, "supervisor01", "Ricardo Alarcón", Rol.SUPERVISOR_MANTENIMIENTO);
    private final Usuario noc = new Usuario(2, "noc01", "Lucía Paredes", Rol.INGENIERO_NOC);

    @BeforeEach
    void setUp() {
        servicio = new NodoService(nodoDAO);
    }

    private Nodo nodoValido() {
        Nodo n = new Nodo();
        n.setCodigo(" eb-lim-900 ");
        n.setNombre("San Isidro 99");
        n.setIdRegion(1);
        n.setTipoNodo("Torre Autosoportada");
        n.setTecnologia("LTE/5G NR");
        n.setLatitud(new BigDecimal("-12.0975"));
        n.setLongitud(new BigDecimal("-77.0365"));
        n.setAlturaTorre(new BigDecimal("45"));
        n.setTipoEnergia("Red Comercial");
        n.setEstado(Nodo.ESTADO_ACTIVO);
        n.setFechaInstalacion(LocalDate.of(2020, 5, 10));
        return n;
    }

    @Test
    @DisplayName("Nodo nuevo válido: normaliza el código y lo inserta")
    void insertaNodoValido() throws Exception {
        Nodo n = nodoValido();
        when(nodoDAO.existeCodigo("EB-LIM-900", 0)).thenReturn(false);

        servicio.guardar(n, supervisor);

        assertEquals("EB-LIM-900", n.getCodigo());
        verify(nodoDAO).insertar(n);
        verify(nodoDAO, never()).actualizar(any());
    }

    @Test
    @DisplayName("Nodo existente: se actualiza")
    void actualizaNodoExistente() throws Exception {
        Nodo n = nodoValido();
        n.setIdNodo(10);
        when(nodoDAO.existeCodigo("EB-LIM-900", 10)).thenReturn(false);

        servicio.guardar(n, supervisor);

        verify(nodoDAO).actualizar(n);
    }

    @Test
    @DisplayName("Código duplicado: se rechaza")
    void codigoDuplicado() throws Exception {
        when(nodoDAO.existeCodigo("EB-LIM-900", 0)).thenReturn(true);

        NegocioException e = assertThrows(NegocioException.class, () -> servicio.guardar(nodoValido(), supervisor));
        assertTrue(e.getMessage().contains("Ya existe"));
        verify(nodoDAO, never()).insertar(any());
    }

    @Test
    @DisplayName("Formato de código inválido")
    void formatoCodigo() {
        Nodo n = nodoValido();
        n.setCodigo("LIMA-1");
        assertThrows(NegocioException.class, () -> servicio.guardar(n, supervisor));
    }

    @Test
    @DisplayName("Coordenadas fuera del Perú")
    void coordenadasFueraDelPeru() {
        Nodo n = nodoValido();
        n.setLatitud(new BigDecimal("40.4168"));
        NegocioException e = assertThrows(NegocioException.class, () -> servicio.guardar(n, supervisor));
        assertTrue(e.getMessage().contains("territorio peruano"));
    }

    @Test
    @DisplayName("Altura de torre negativa")
    void alturaNegativa() {
        Nodo n = nodoValido();
        n.setAlturaTorre(new BigDecimal("-5"));
        assertThrows(NegocioException.class, () -> servicio.guardar(n, supervisor));
    }

    @Test
    @DisplayName("Campos obligatorios vacíos")
    void obligatorios() {
        Nodo sinNombre = nodoValido();
        sinNombre.setNombre("  ");
        assertThrows(NegocioException.class, () -> servicio.guardar(sinNombre, supervisor));

        Nodo sinTecnologia = nodoValido();
        sinTecnologia.setTecnologia(null);
        assertThrows(NegocioException.class, () -> servicio.guardar(sinTecnologia, supervisor));
    }

    @Test
    @DisplayName("El Ingeniero NOC solo consulta: no puede guardar")
    void nocNoEdita() throws Exception {
        assertFalse(servicio.puedeEditar(noc));
        assertThrows(NegocioException.class, () -> servicio.guardar(nodoValido(), noc));
        verify(nodoDAO, never()).insertar(any());
    }

    @Test
    @DisplayName("No se da de baja un nodo con OT abiertas")
    void bajaConOrdenesAbiertas() throws Exception {
        Nodo n = nodoValido();
        n.setIdNodo(10);
        when(nodoDAO.contarOrdenesAbiertas(10)).thenReturn(2);

        NegocioException e = assertThrows(NegocioException.class, () -> servicio.darDeBaja(n, supervisor));
        assertTrue(e.getMessage().contains("2 orden"));
        verify(nodoDAO, never()).darDeBaja(anyInt());
    }

    @Test
    @DisplayName("Baja de un nodo sin OT abiertas")
    void bajaCorrecta() throws Exception {
        Nodo n = nodoValido();
        n.setIdNodo(10);
        when(nodoDAO.contarOrdenesAbiertas(10)).thenReturn(0);
        when(nodoDAO.darDeBaja(10)).thenReturn(true);

        servicio.darDeBaja(n, supervisor);

        verify(nodoDAO).darDeBaja(10);
    }

    @Test
    @DisplayName("OPT-32: si se abre una OT entre la validación y la baja, no se da de baja")
    void bajaRechazadaPorLaBaseDeDatos() throws Exception {
        Nodo n = nodoValido();
        n.setIdNodo(10);
        when(nodoDAO.contarOrdenesAbiertas(10)).thenReturn(0);
        when(nodoDAO.darDeBaja(10)).thenReturn(false);

        NegocioException e = assertThrows(NegocioException.class, () -> servicio.darDeBaja(n, supervisor));
        assertTrue(e.getMessage().contains("No se pudo dar de baja"));
    }

    @Test
    @DisplayName("El Ingeniero NOC no puede dar de baja nodos")
    void nocNoDaDeBaja() throws Exception {
        Nodo n = nodoValido();
        n.setIdNodo(10);
        assertThrows(NegocioException.class, () -> servicio.darDeBaja(n, noc));
        verify(nodoDAO, never()).darDeBaja(anyInt());
    }
}
