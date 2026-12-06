package edu.uni.optinet.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModuloTest {

    @Test
    @DisplayName("Solo el Administrador ve la auditoría")
    void auditoriaSoloAdmin() {
        for (Rol rol : Rol.values()) {
            assertEquals(rol == Rol.ADMINISTRADOR, Modulo.AUDITORIA.permitidoPara(rol));
        }
    }

    @Test
    @DisplayName("El Jefe de Almacén ve Inventario pero no Nodos ni Tickets")
    void jefeAlmacen() {
        assertTrue(Modulo.INVENTARIO.permitidoPara(Rol.JEFE_ALMACEN));
        assertFalse(Modulo.NODOS.permitidoPara(Rol.JEFE_ALMACEN));
        assertFalse(Modulo.TICKETS.permitidoPara(Rol.JEFE_ALMACEN));
    }

    @Test
    @DisplayName("El Técnico de Campo ve sus Órdenes de Trabajo")
    void tecnico() {
        assertTrue(Modulo.ORDENES_TRABAJO.permitidoPara(Rol.TECNICO_CAMPO));
        assertFalse(Modulo.INVENTARIO.permitidoPara(Rol.TECNICO_CAMPO));
    }

    @Test
    @DisplayName("Reportes: Administrador, Ingeniero NOC y Supervisor")
    void reportes() {
        assertTrue(Modulo.REPORTES.permitidoPara(Rol.ADMINISTRADOR));
        assertTrue(Modulo.REPORTES.permitidoPara(Rol.INGENIERO_NOC));
        assertTrue(Modulo.REPORTES.permitidoPara(Rol.SUPERVISOR_MANTENIMIENTO));
        assertFalse(Modulo.REPORTES.permitidoPara(Rol.TECNICO_CAMPO));
        assertFalse(Modulo.REPORTES.permitidoPara(Rol.JEFE_ALMACEN));
    }

    @Test
    @DisplayName("Sin rol no hay acceso")
    void sinRol() {
        assertFalse(Modulo.NODOS.permitidoPara(null));
    }

    @Test
    @DisplayName("El nombre del rol coincide con la tabla Rol")
    void rolDesdeNombre() {
        assertEquals(Rol.TECNICO_CAMPO, Rol.desdeNombre("Técnico de Campo"));
        assertEquals(Rol.JEFE_ALMACEN, Rol.desdeNombre("jefe de almacén"));
        assertThrows(IllegalArgumentException.class, () -> Rol.desdeNombre("Invitado"));
    }
}
