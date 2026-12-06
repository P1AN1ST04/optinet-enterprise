package edu.uni.optinet.datos.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import edu.uni.optinet.datos.ConexionBD;
import edu.uni.optinet.datos.ReporteDAO;
import edu.uni.optinet.modelo.DatosConfiabilidad;

/**
 * Implementación JDBC de ReporteDAO.
 */
public class ReporteDAOImpl implements ReporteDAO {

    private static final String SQL_CONFIABILIDAD =
            "SELECT Codigo, Nombre, Region, Fallas, Reparadas, MinutosReparacion, MinutosFuera "
            + "FROM dbo.fn_ConfiabilidadNodo(?, ?) ORDER BY Codigo";

    @Override
    public List<DatosConfiabilidad> datosConfiabilidad(LocalDateTime desde, LocalDateTime hasta) throws SQLException {
        List<DatosConfiabilidad> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_CONFIABILIDAD)) {
            ps.setTimestamp(1, Timestamp.valueOf(desde));
            ps.setTimestamp(2, Timestamp.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new DatosConfiabilidad(
                            rs.getString("Codigo"),
                            rs.getString("Nombre"),
                            rs.getString("Region"),
                            rs.getInt("Fallas"),
                            rs.getInt("Reparadas"),
                            rs.getLong("MinutosReparacion"),
                            rs.getLong("MinutosFuera")));
                }
            }
        }
        return lista;
    }
}
