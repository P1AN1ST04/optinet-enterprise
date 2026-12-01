package edu.uni.optinet.modelo;

import java.math.BigDecimal;

/**
 * Repuesto del almacén (tabla Repuesto).
 */
public class Repuesto {

    public static final String[] FAMILIAS = {
        "Módulos Ópticos", "Radio y RF", "Banda Base", "Energía", "Cableado y Conectores", "Antenas"
    };
    public static final String ALERTA_NORMAL = "Normal";
    public static final String ALERTA_REORDEN = "Reordenar";
    public static final String ALERTA_STOCK_BAJO = "Stock bajo";

    private int idRepuesto;
    private String codigoParte;
    private String descripcion;
    private String familia;
    private String unidadMedida;
    private int stockActual;
    private int stockMinimo;
    private int puntoReorden;
    private BigDecimal costoUnitario;

    /** Stock bajo el mínimo → "Stock bajo"; en o bajo el punto de reorden → "Reordenar". */
    public String getAlerta() {
        if (stockActual < stockMinimo) {
            return ALERTA_STOCK_BAJO;
        }
        if (stockActual <= puntoReorden) {
            return ALERTA_REORDEN;
        }
        return ALERTA_NORMAL;
    }

    public int getIdRepuesto() { return idRepuesto; }
    public void setIdRepuesto(int idRepuesto) { this.idRepuesto = idRepuesto; }

    public String getCodigoParte() { return codigoParte; }
    public void setCodigoParte(String codigoParte) { this.codigoParte = codigoParte; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getFamilia() { return familia; }
    public void setFamilia(String familia) { this.familia = familia; }

    public String getUnidadMedida() { return unidadMedida; }
    public void setUnidadMedida(String unidadMedida) { this.unidadMedida = unidadMedida; }

    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }

    public int getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }

    public int getPuntoReorden() { return puntoReorden; }
    public void setPuntoReorden(int puntoReorden) { this.puntoReorden = puntoReorden; }

    public BigDecimal getCostoUnitario() { return costoUnitario; }
    public void setCostoUnitario(BigDecimal costoUnitario) { this.costoUnitario = costoUnitario; }

    @Override
    public String toString() {
        return codigoParte + " - " + descripcion;
    }
}
