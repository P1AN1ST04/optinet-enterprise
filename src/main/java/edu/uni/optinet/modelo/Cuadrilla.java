package edu.uni.optinet.modelo;

/**
 * Cuadrilla técnica de campo (tabla Cuadrilla).
 */
public record Cuadrilla(int idCuadrilla, String nombre, String region) {

    @Override
    public String toString() {
        return nombre + " (" + region + ")";
    }
}
