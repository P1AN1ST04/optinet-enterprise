package edu.uni.optinet.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EstadoSLATest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 1, 8, 0);
    private static final LocalDateTime LIMITE = INICIO.plusHours(4); // P1

    @Test
    @DisplayName("Con más del 25 % del plazo restante: en plazo")
    void enPlazo() {
        assertEquals(EstadoSLA.EN_PLAZO, EstadoSLA.calcular(INICIO, LIMITE, null, INICIO.plusHours(1)));
    }

    @Test
    @DisplayName("Con 25 % o menos del plazo restante: por vencer")
    void porVencer() {
        assertEquals(EstadoSLA.POR_VENCER, EstadoSLA.calcular(INICIO, LIMITE, null, INICIO.plusHours(3)));
    }

    @Test
    @DisplayName("Pasada la fecha límite sin cerrar: vencido")
    void vencido() {
        assertEquals(EstadoSLA.VENCIDO, EstadoSLA.calcular(INICIO, LIMITE, null, INICIO.plusHours(5)));
    }

    @Test
    @DisplayName("Cerrada antes o después del límite: cumplido / fuera de SLA")
    void cerrada() {
        assertEquals(EstadoSLA.CUMPLIDO, EstadoSLA.calcular(INICIO, LIMITE, INICIO.plusHours(2), INICIO.plusDays(3)));
        assertEquals(EstadoSLA.INCUMPLIDO, EstadoSLA.calcular(INICIO, LIMITE, INICIO.plusHours(6), INICIO.plusDays(3)));
    }
}
