package edu.uni.optinet.datos.impl;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import edu.uni.optinet.datos.ConexionBD;
import edu.uni.optinet.datos.RepuestoDAO;
import edu.uni.optinet.modelo.MovimientoInventario;
import edu.uni.optinet.modelo.Repuesto;

/**
 * Implementación JDBC de RepuestoDAO. Las entradas y salidas usan los
 * procedimientos almacenados transaccionales.
 */
public class RepuestoDAOImpl implements RepuestoDAO {

    private static final String SQL_LISTAR =
            "SELECT IdRepuesto, CodigoParte, Descripcion, Familia, UnidadMedida, StockActual, StockMinimo, "
            + "PuntoReorden, CostoUnitario FROM dbo.Repuesto "
            + "WHERE Activo = 1 "
            + "AND (? IS NULL OR CodigoParte LIKE ? OR Descripcion LIKE ?) "
            + "AND (? IS NULL OR Familia = ?) "
            + "ORDER BY CASE WHEN StockActual < StockMinimo THEN 0 WHEN StockActual <= PuntoReorden THEN 1 ELSE 2 END, "
            + "CodigoParte";

    private static final String SQL_SALIDA = "{call dbo.sp_SalidaRepuesto(?, ?, ?, ?, ?, ?, ?)}";
    private static final String SQL_ENTRADA = "{call dbo.sp_EntradaRepuesto(?, ?, ?, ?, ?, ?)}";

    private static final String SQL_MOVIMIENTOS =
            "SELECT TOP (?) m.Fecha, m.TipoMovimiento, m.Cantidad, ot.Codigo AS CodigoOT, m.NumeroSerie, "
            + "m.NumeroLote, m.GuiaRemision, u.NombreUsuario, m.Observacion "
            + "FROM dbo.MovimientoInventario m "
            + "JOIN dbo.Usuario u ON u.IdUsuario = m.IdUsuario "
            + "LEFT JOIN dbo.OrdenTrabajo ot ON ot.IdOT = m.IdOT "
            + "WHERE m.IdRepuesto = ? ORDER BY m.Fecha DESC, m.IdMovimiento DESC";

    @Override
    public List<Repuesto> listar(String texto, String familia) throws SQLException {
        List<Repuesto> lista = new ArrayList<>();
        String patron = (texto == null || texto.isBlank()) ? null : "%" + texto.trim() + "%";
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR)) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            ps.setString(3, patron);
            ps.setString(4, familia);
            ps.setString(5, familia);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Repuesto r = new Repuesto();
                    r.setIdRepuesto(rs.getInt("IdRepuesto"));
                    r.setCodigoParte(rs.getString("CodigoParte"));
                    r.setDescripcion(rs.getString("Descripcion"));
                    r.setFamilia(rs.getString("Familia"));
                    r.setUnidadMedida(rs.getString("UnidadMedida"));
                    r.setStockActual(rs.getInt("StockActual"));
                    r.setStockMinimo(rs.getInt("StockMinimo"));
                    r.setPuntoReorden(rs.getInt("PuntoReorden"));
                    r.setCostoUnitario(rs.getBigDecimal("CostoUnitario"));
                    lista.add(r);
                }
            }
        }
        return lista;
    }

    @Override
    public int registrarSalida(int idRepuesto, int cantidad, int idOT, int idUsuario, String numeroSerie,
                               String numeroLote, String observacion) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             CallableStatement cs = con.prepareCall(SQL_SALIDA)) {
            cs.setInt(1, idRepuesto);
            cs.setInt(2, cantidad);
            cs.setInt(3, idOT);
            cs.setInt(4, idUsuario);
            cs.setString(5, numeroSerie);
            cs.setString(6, numeroLote);
            cs.setString(7, observacion);
            try (ResultSet rs = cs.executeQuery()) {
                return rs.next() ? rs.getInt("StockActual") : -1;
            }
        }
    }

    @Override
    public int registrarEntrada(int idRepuesto, int cantidad, int idUsuario, String guiaRemision,
                                String numeroLote, String observacion) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             CallableStatement cs = con.prepareCall(SQL_ENTRADA)) {
            cs.setInt(1, idRepuesto);
            cs.setInt(2, cantidad);
            cs.setInt(3, idUsuario);
            cs.setString(4, guiaRemision);
            cs.setString(5, numeroLote);
            cs.setString(6, observacion);
            try (ResultSet rs = cs.executeQuery()) {
                return rs.next() ? rs.getInt("StockActual") : -1;
            }
        }
    }

    @Override
    public List<MovimientoInventario> listarMovimientos(int idRepuesto, int limite) throws SQLException {
        List<MovimientoInventario> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_MOVIMIENTOS)) {
            ps.setInt(1, limite);
            ps.setInt(2, idRepuesto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp fecha = rs.getTimestamp("Fecha");
                    lista.add(new MovimientoInventario(
                            fecha == null ? null : fecha.toLocalDateTime(),
                            rs.getString("TipoMovimiento"),
                            rs.getInt("Cantidad"),
                            rs.getString("CodigoOT"),
                            rs.getString("NumeroSerie"),
                            rs.getString("NumeroLote"),
                            rs.getString("GuiaRemision"),
                            rs.getString("NombreUsuario"),
                            rs.getString("Observacion")));
                }
            }
        }
        return lista;
    }
}
