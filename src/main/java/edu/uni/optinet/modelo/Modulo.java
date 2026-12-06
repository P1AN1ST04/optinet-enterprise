package edu.uni.optinet.modelo;

import java.util.EnumSet;
import java.util.Set;

/**
 * Módulos del menú principal y los roles que pueden usarlos (RBAC).
 */
public enum Modulo {

    NODOS("Nodos", "Nodos.fxml",
            EnumSet.of(Rol.ADMINISTRADOR, Rol.INGENIERO_NOC, Rol.SUPERVISOR_MANTENIMIENTO)),
    ORDENES_TRABAJO("Órdenes de Trabajo", "OrdenesTrabajo.fxml",
            EnumSet.of(Rol.ADMINISTRADOR, Rol.INGENIERO_NOC, Rol.SUPERVISOR_MANTENIMIENTO, Rol.TECNICO_CAMPO)),
    INVENTARIO("Inventario", "Inventario.fxml",
            EnumSet.of(Rol.ADMINISTRADOR, Rol.SUPERVISOR_MANTENIMIENTO, Rol.JEFE_ALMACEN)),
    TICKETS("Tickets NOC", "Tickets.fxml",
            EnumSet.of(Rol.ADMINISTRADOR, Rol.INGENIERO_NOC, Rol.SUPERVISOR_MANTENIMIENTO)),
    REPORTES("Reportes", "Reportes.fxml",
            EnumSet.of(Rol.ADMINISTRADOR, Rol.INGENIERO_NOC, Rol.SUPERVISOR_MANTENIMIENTO)),
    AUDITORIA("Auditoría", "Auditoria.fxml",
            EnumSet.of(Rol.ADMINISTRADOR));

    private final String titulo;
    private final String vista;
    private final Set<Rol> rolesPermitidos;

    Modulo(String titulo, String vista, Set<Rol> rolesPermitidos) {
        this.titulo = titulo;
        this.vista = vista;
        this.rolesPermitidos = rolesPermitidos;
    }

    public String getTitulo() {
        return titulo;
    }

    /** Nombre del archivo FXML dentro de /edu/uni/optinet/vista/. */
    public String getVista() {
        return vista;
    }

    public boolean permitidoPara(Rol rol) {
        return rol != null && rolesPermitidos.contains(rol);
    }
}
