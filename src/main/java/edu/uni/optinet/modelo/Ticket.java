package edu.uni.optinet.modelo;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Ticket de incidencia del NOC con severidad P1-P4 (tabla Ticket).
 */
public class Ticket {

    public static final String[] SEVERIDADES = { "P1", "P2", "P3", "P4" };

    public static final String ABIERTO = "Abierto";
    public static final String EN_ATENCION = "En Atención";
    public static final String ESCALADO = "Escalado";
    public static final String RESUELTO = "Resuelto";
    public static final String CERRADO = "Cerrado";
    public static final String[] ESTADOS = { ABIERTO, EN_ATENCION, ESCALADO, RESUELTO, CERRADO };
    private static final Set<String> FINALES = Set.of(RESUELTO, CERRADO);

    private int idTicket;
    private String codigo;
    private int idNodo;
    private String codigoNodo;
    private String titulo;
    private String descripcion;
    private String severidad;
    private String estado;
    private LocalDateTime fechaApertura;
    private LocalDateTime fechaVencimientoSLA;
    private LocalDateTime fechaCierre;
    private String registradoPor;

    public boolean estaAbierto() {
        return estado != null && !FINALES.contains(estado);
    }

    public int getIdTicket() { return idTicket; }
    public void setIdTicket(int idTicket) { this.idTicket = idTicket; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public int getIdNodo() { return idNodo; }
    public void setIdNodo(int idNodo) { this.idNodo = idNodo; }

    public String getCodigoNodo() { return codigoNodo; }
    public void setCodigoNodo(String codigoNodo) { this.codigoNodo = codigoNodo; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getSeveridad() { return severidad; }
    public void setSeveridad(String severidad) { this.severidad = severidad; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public LocalDateTime getFechaApertura() { return fechaApertura; }
    public void setFechaApertura(LocalDateTime fechaApertura) { this.fechaApertura = fechaApertura; }

    public LocalDateTime getFechaVencimientoSLA() { return fechaVencimientoSLA; }
    public void setFechaVencimientoSLA(LocalDateTime fechaVencimientoSLA) { this.fechaVencimientoSLA = fechaVencimientoSLA; }

    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime fechaCierre) { this.fechaCierre = fechaCierre; }

    public String getRegistradoPor() { return registradoPor; }
    public void setRegistradoPor(String registradoPor) { this.registradoPor = registradoPor; }
}
