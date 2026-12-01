package edu.uni.optinet.modelo;

/**
 * Perfiles de usuario del sistema (tabla Rol).
 * El nombre coincide exactamente con Rol.Nombre en la base de datos.
 */
public enum Rol {

    ADMINISTRADOR("Administrador"),
    INGENIERO_NOC("Ingeniero NOC"),
    SUPERVISOR_MANTENIMIENTO("Supervisor de Mantenimiento"),
    TECNICO_CAMPO("Técnico de Campo"),
    JEFE_ALMACEN("Jefe de Almacén");

    private final String nombre;

    Rol(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }

    public static Rol desdeNombre(String nombre) {
        for (Rol rol : values()) {
            if (rol.nombre.equalsIgnoreCase(nombre)) {
                return rol;
            }
        }
        throw new IllegalArgumentException("Rol desconocido: " + nombre);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
