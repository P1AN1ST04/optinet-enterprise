package edu.uni.optinet.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.uni.optinet.datos.ReporteDAO;
import edu.uni.optinet.modelo.DatosConfiabilidad;
import edu.uni.optinet.modelo.IndicadorNodo;
import edu.uni.optinet.modelo.ReporteConfiabilidad;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    /** "Hoy" fijo para las pruebas: 10/12/2026 12:00. */
    private static final Clock RELOJ = Clock.fixed(LocalDateTime.of(2026, 12, 10, 12, 0).atZone(LIMA).toInstant(), LIMA);

    @Mock
    private ReporteDAO dao;

    private ReporteService servicio;
    private final Usuario admin = new Usuario(1, "admin", "Administrador", Rol.ADMINISTRADOR);
    private final Usuario noc = new Usuario(2, "noc01", "Lucía Paredes", Rol.INGENIERO_NOC);
    private final Usuario almacen = new Usuario(6, "almacen01", "Jefe de Almacén", Rol.JEFE_ALMACEN);

    // Noviembre completo: 30 días = 43 200 minutos
    private final LocalDate desde = LocalDate.of(2026, 11, 1);
    private final LocalDate hasta = LocalDate.of(2026, 11, 30);
    private static final long NOVIEMBRE = 43_200;

    @BeforeEach
    void setUp() {
        servicio = new ReporteService(dao, RELOJ);
    }

    @Test
    @DisplayName("Calcula MTTR, MTBF y disponibilidad de un nodo con 2 fallas")
    void indicadoresDeUnNodo() {
        // 2 fallas, ambas reparadas en 3 h y 5 h; 8 h (480 min) fuera de servicio
        IndicadorNodo n = ReporteService.indicador(
                new DatosConfiabilidad("EB-LIM-001", "Miraflores", "Lima", 2, 2, 480, 480), NOVIEMBRE);

        assertEquals(new BigDecimal("4.00"), n.mttrHoras());           // 480 / 2 / 60
        assertEquals(new BigDecimal("356.00"), n.mtbfHoras());         // (43 200 - 480) / 2 / 60
        assertEquals(new BigDecimal("98.889"), n.disponibilidad());    // 42 720 / 43 200
        assertFalse(n.cumpleMeta());
    }

    @Test
    @DisplayName("Un nodo sin fallas tiene 100 % de disponibilidad y sin MTTR ni MTBF")
    void nodoSinFallas() {
        IndicadorNodo n = ReporteService.indicador(
                new DatosConfiabilidad("EB-LIM-002", "San Isidro", "Lima", 0, 0, 0, 0), NOVIEMBRE);

        assertNull(n.mttrHoras());
        assertNull(n.mtbfHoras());
        assertEquals(new BigDecimal("100.000"), n.disponibilidad());
        assertTrue(n.cumpleMeta());
    }

    @Test
    @DisplayName("El tiempo fuera nunca supera el periodo (disponibilidad mínima 0 %)")
    void tiempoFueraRecortado() {
        IndicadorNodo n = ReporteService.indicador(
                new DatosConfiabilidad("EB-LIM-003", "Surco", "Lima", 1, 0, 0, NOVIEMBRE * 2), NOVIEMBRE);

        assertEquals(new BigDecimal("0.000"), n.disponibilidad());
        assertEquals(new BigDecimal("0.00"), n.mtbfHoras());
        assertNull(n.mttrHoras());
    }

    @Test
    @DisplayName("El reporte suma la red y ordena los nodos de menor a mayor disponibilidad")
    void reporteDeLaRed() throws Exception {
        when(dao.datosConfiabilidad(LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 12, 1, 0, 0)))
                .thenReturn(List.of(
                        new DatosConfiabilidad("EB-LIM-002", "San Isidro", "Lima", 0, 0, 0, 0),
                        new DatosConfiabilidad("EB-LIM-001", "Miraflores", "Lima", 2, 2, 480, 480),
                        new DatosConfiabilidad("EB-CUS-001", "Cusco Centro", "Cusco", 1, 1, 60, 60)));

        ReporteConfiabilidad r = servicio.generar(desde, hasta, admin);

        assertEquals(List.of("EB-LIM-001", "EB-CUS-001", "EB-LIM-002"),
                r.nodos().stream().map(IndicadorNodo::codigo).toList());
        assertEquals(3, r.totalFallas());
        assertEquals(new BigDecimal("3.00"), r.mttrHoras());           // 540 min / 3 reparadas
        assertEquals(new BigDecimal("717.00"), r.mtbfHoras());         // (129 600 - 540) / 3 / 60
        assertEquals(new BigDecimal("99.583"), r.disponibilidad());    // 129 060 / 129 600
        assertEquals(1, r.nodosBajoMeta());                            // solo EB-LIM-001 (98.889 %); EB-CUS-001 tiene 99.861 %
    }

    @Test
    @DisplayName("Si el periodo llega a hoy, se corta en la hora actual")
    void periodoHastaHoy() throws Exception {
        LocalDate hoy = LocalDate.of(2026, 12, 10);
        when(dao.datosConfiabilidad(LocalDateTime.of(2026, 12, 10, 0, 0), LocalDateTime.of(2026, 12, 10, 12, 0)))
                .thenReturn(List.of(new DatosConfiabilidad("EB-LIM-001", "Miraflores", "Lima", 1, 0, 0, 72)));

        ReporteConfiabilidad r = servicio.generar(hoy, hoy, noc);

        assertEquals(new BigDecimal("90.000"), r.disponibilidad());    // 648 / 720
        assertNull(r.mttrHoras());
    }

    @Test
    @DisplayName("Un periodo que empieza en el futuro se rechaza")
    void periodoFuturo() throws Exception {
        LocalDate manana = LocalDate.of(2026, 12, 11);
        NegocioException e = assertThrows(NegocioException.class, () -> servicio.generar(manana, manana, admin));
        assertEquals("El periodo seleccionado todavía no tiene horas transcurridas.", e.getMessage());
        verify(dao, never()).datosConfiabilidad(any(), any());
    }

    @Test
    @DisplayName("Valida las fechas del periodo")
    void validaPeriodo() throws Exception {
        assertEquals("Seleccione la fecha inicial y la fecha final del periodo.",
                assertThrows(NegocioException.class, () -> servicio.generar(null, hasta, admin)).getMessage());
        assertEquals("La fecha inicial no puede ser posterior a la fecha final.",
                assertThrows(NegocioException.class, () -> servicio.generar(hasta, desde, admin)).getMessage());
        assertEquals("El periodo no puede superar un año.",
                assertThrows(NegocioException.class,
                        () -> servicio.generar(LocalDate.of(2025, 1, 1), hasta, admin)).getMessage());
        verify(dao, never()).datosConfiabilidad(any(), any());
    }

    @Test
    @DisplayName("El Jefe de Almacén no puede ver los reportes")
    void permisos() throws Exception {
        assertTrue(servicio.puedeVer(admin));
        assertTrue(servicio.puedeVer(noc));
        assertFalse(servicio.puedeVer(almacen));
        assertFalse(servicio.puedeVer(null));
        assertThrows(NegocioException.class, () -> servicio.generar(desde, hasta, almacen));
        verify(dao, never()).datosConfiabilidad(any(), any());
    }

    @Test
    @DisplayName("Sin nodos activos el reporte no tiene indicadores de red")
    void sinNodos() throws Exception {
        when(dao.datosConfiabilidad(any(), any())).thenReturn(List.of());
        ReporteConfiabilidad r = servicio.generar(desde, hasta, admin);
        assertNull(r.disponibilidad());
        assertNull(r.mtbfHoras());
        assertEquals(0, r.nodosBajoMeta());
    }

    @Test
    @DisplayName("El CSV usa punto y coma, coma decimal en es-ES y escapa los textos")
    void exportaCsv() throws Exception {
        when(dao.datosConfiabilidad(any(), any())).thenReturn(List.of(
                new DatosConfiabilidad("EB-LIM-001", "Miraflores; sector 2", "Lima", 2, 2, 480, 480)));
        String csv = servicio.aCsv(servicio.generar(desde, hasta, admin), Locale.forLanguageTag("es-ES"));

        String[] lineas = csv.split("\n");
        assertEquals("Código;Nodo;Región;Fallas;MTTR (h);MTBF (h);Disponibilidad (%);Cumple meta 99,85 %", lineas[2]);
        assertEquals("EB-LIM-001;\"Miraflores; sector 2\";Lima;2;4,00;356,00;98,889;No", lineas[3]);
    }

    @Test
    @DisplayName("En es-PE el CSV usa punto decimal para que Excel lea los números")
    void exportaCsvPuntoDecimal() throws Exception {
        when(dao.datosConfiabilidad(any(), any())).thenReturn(List.of(
                new DatosConfiabilidad("EB-LIM-001", "Miraflores", "Lima", 2, 2, 480, 480)));
        String csv = servicio.aCsv(servicio.generar(desde, hasta, admin), Locale.forLanguageTag("es-PE"));

        String[] lineas = csv.split("\n");
        assertEquals("Código;Nodo;Región;Fallas;MTTR (h);MTBF (h);Disponibilidad (%);Cumple meta 99.85 %", lineas[2]);
        assertEquals("EB-LIM-001;Miraflores;Lima;2;4.00;356.00;98.889;No", lineas[3]);
    }
    @Test
    @DisplayName("El periodo por defecto son los últimos 90 días")
    void periodoPorDefecto() {
        LocalDate[] p = servicio.periodoPorDefecto();
        assertEquals(LocalDate.of(2026, 9, 12), p[0]);
        assertEquals(LocalDate.of(2026, 12, 10), p[1]);
    }
}
