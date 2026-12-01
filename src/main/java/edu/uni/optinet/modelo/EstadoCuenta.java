package edu.uni.optinet.modelo;

/**
 * Estado de la cuenta después de registrar un intento de login
 * (resultado de sp_RegistrarIntentoLogin).
 */
public record EstadoCuenta(int intentosFallidos, boolean bloqueado) {
}
