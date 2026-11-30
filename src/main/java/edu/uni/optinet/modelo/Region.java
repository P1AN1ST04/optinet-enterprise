package edu.uni.optinet.modelo;

/**
 * Región del Perú (tabla Region).
 */
public record Region(int idRegion, String nombre) {

    @Override
    public String toString() {
        return nombre;
    }
}
