package edu.uni.optinet.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Estación base o nodo de telecomunicaciones (tabla Nodo).
 */
public class Nodo {

    public static final String[] TIPOS = {
        "Torre Autosoportada", "Torre Ventada", "Monopolo", "Nodo de Fibra", "Enlace Microondas"
    };
    public static final String[] TECNOLOGIAS = {
        "3G", "LTE", "LTE/5G NR", "5G NR", "Microondas", "Fibra Óptica"
    };
    public static final String[] ENERGIAS = {
        "Red Comercial", "Grupo Electrógeno", "Paneles Solares", "Híbrido"
    };
    public static final String ESTADO_ACTIVO = "Activo";
    public static final String ESTADO_MANTENIMIENTO = "En Mantenimiento";
    public static final String ESTADO_FUERA_SERVICIO = "Fuera de Servicio";
    public static final String[] ESTADOS = { ESTADO_ACTIVO, ESTADO_MANTENIMIENTO, ESTADO_FUERA_SERVICIO };

    private int idNodo;
    private String codigo;
    private String nombre;
    private int idRegion;
    private String region;
    private String tipoNodo;
    private String tecnologia;
    private BigDecimal latitud;
    private BigDecimal longitud;
    private BigDecimal altitud;
    private BigDecimal alturaTorre;
    private String tipoEnergia;
    private String estado = ESTADO_ACTIVO;
    private LocalDate fechaInstalacion;

    public int getIdNodo() { return idNodo; }
    public void setIdNodo(int idNodo) { this.idNodo = idNodo; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public int getIdRegion() { return idRegion; }
    public void setIdRegion(int idRegion) { this.idRegion = idRegion; }

    /** Nombre de la región (solo lectura, viene del JOIN). */
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getTipoNodo() { return tipoNodo; }
    public void setTipoNodo(String tipoNodo) { this.tipoNodo = tipoNodo; }

    public String getTecnologia() { return tecnologia; }
    public void setTecnologia(String tecnologia) { this.tecnologia = tecnologia; }

    public BigDecimal getLatitud() { return latitud; }
    public void setLatitud(BigDecimal latitud) { this.latitud = latitud; }

    public BigDecimal getLongitud() { return longitud; }
    public void setLongitud(BigDecimal longitud) { this.longitud = longitud; }

    public BigDecimal getAltitud() { return altitud; }
    public void setAltitud(BigDecimal altitud) { this.altitud = altitud; }

    public BigDecimal getAlturaTorre() { return alturaTorre; }
    public void setAlturaTorre(BigDecimal alturaTorre) { this.alturaTorre = alturaTorre; }

    public String getTipoEnergia() { return tipoEnergia; }
    public void setTipoEnergia(String tipoEnergia) { this.tipoEnergia = tipoEnergia; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public LocalDate getFechaInstalacion() { return fechaInstalacion; }
    public void setFechaInstalacion(LocalDate fechaInstalacion) { this.fechaInstalacion = fechaInstalacion; }

    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }
}
