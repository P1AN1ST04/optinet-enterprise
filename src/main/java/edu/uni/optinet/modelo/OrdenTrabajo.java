package edu.uni.optinet.modelo;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Orden de trabajo de mantenimiento preventivo o correctivo (tabla OrdenTrabajo).
 */
public class OrdenTrabajo {

    public static final String[] TIPOS = { "Preventivo", "Correctivo" };
    public static final String[] PRIORIDADES = { "P1", "P2", "P3", "P4" };

    public static final String PENDIENTE = "Pendiente";
    public static final String ASIGNADA = "Asignada";
    public static final String EN_PROCESO = "En Proceso";
    public static final String EN_ESPERA = "En Espera de Materiales";
    public static final String CERRADA = "Cerrada";
    public static final String CANCELADA = "Cancelada";
    public static final String[] ESTADOS = { PENDIENTE, ASIGNADA, EN_PROCESO, EN_ESPERA, CERRADA, CANCELADA };
    private static final Set<String> FINALES = Set.of(CERRADA, CANCELADA);

    private int idOT;
    private String codigo;
    private int idNodo;
    private String codigoNodo;
    private String nombreNodo;
    private Integer idTicket;
    private String tipo;
    private String prioridad;
    private String estado;
    private String descripcion;
    private String diagnostico;
    private Integer idCuadrilla;
    private String cuadrilla;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaLimiteSLA;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaCierre;

    public boolean estaAbierta() {
        return estado != null && !FINALES.contains(estado);
    }

    public int getIdOT() { return idOT; }
    public void setIdOT(int idOT) { this.idOT = idOT; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public int getIdNodo() { return idNodo; }
    public void setIdNodo(int idNodo) { this.idNodo = idNodo; }

    public String getCodigoNodo() { return codigoNodo; }
    public void setCodigoNodo(String codigoNodo) { this.codigoNodo = codigoNodo; }

    public String getNombreNodo() { return nombreNodo; }
    public void setNombreNodo(String nombreNodo) { this.nombreNodo = nombreNodo; }

    public Integer getIdTicket() { return idTicket; }
    public void setIdTicket(Integer idTicket) { this.idTicket = idTicket; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getPrioridad() { return prioridad; }
    public void setPrioridad(String prioridad) { this.prioridad = prioridad; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }

    public Integer getIdCuadrilla() { return idCuadrilla; }
    public void setIdCuadrilla(Integer idCuadrilla) { this.idCuadrilla = idCuadrilla; }

    public String getCuadrilla() { return cuadrilla; }
    public void setCuadrilla(String cuadrilla) { this.cuadrilla = cuadrilla; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public LocalDateTime getFechaLimiteSLA() { return fechaLimiteSLA; }
    public void setFechaLimiteSLA(LocalDateTime fechaLimiteSLA) { this.fechaLimiteSLA = fechaLimiteSLA; }

    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDateTime fechaInicio) { this.fechaInicio = fechaInicio; }

    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime fechaCierre) { this.fechaCierre = fechaCierre; }

    @Override
    public String toString() {
        return codigoNodo == null ? codigo : codigo + " · " + codigoNodo + " (" + prioridad + ")";
    }
}
