package edu.uni.optinet.controlador;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.ResourceBundle;

import edu.uni.optinet.datos.impl.ReporteDAOImpl;
import edu.uni.optinet.modelo.IndicadorNodo;
import edu.uni.optinet.modelo.ReporteConfiabilidad;
import edu.uni.optinet.modelo.Usuario;
import edu.uni.optinet.servicio.NegocioException;
import edu.uni.optinet.servicio.ReporteService;
import edu.uni.optinet.servicio.Sesion;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

/**
 * Controlador de Reportes.fxml (Módulo 6): muestra el MTTR, el MTBF y la
 * disponibilidad de la red y de cada nodo en el periodo elegido. Los cálculos
 * los hace ReporteService; aquí solo se leen las fechas y se muestran los datos.
 */
public class ReportesController implements Initializable {

    @FXML private DatePicker dpDesde, dpHasta;
    @FXML private TextField txtBuscar;
    @FXML private Label lblMeta, lblDisponibilidad, lblMTTR, lblMTBF, lblFallas, lblMensaje;
    @FXML private TableView<IndicadorNodo> tablaIndicadores;
    @FXML private TableColumn<IndicadorNodo, String> colCodigo, colNombre, colRegion, colMTTR, colMTBF, colDisponibilidad;
    @FXML private TableColumn<IndicadorNodo, Integer> colFallas;

    private final ReporteService servicio = new ReporteService(new ReporteDAOImpl());
    private Usuario usuario;
    private ReporteConfiabilidad reporte;
    private FilteredList<IndicadorNodo> filtrados;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        usuario = Sesion.usuarioRequerido();
        lblMeta.setText("Meta de disponibilidad: " + ReporteService.META_DISPONIBILIDAD + " %");

        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().codigo()));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nombre()));
        colRegion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().region()));
        colFallas.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().fallas()));
        colMTTR.setCellValueFactory(c -> new SimpleStringProperty(texto(c.getValue().mttrHoras())));
        colMTBF.setCellValueFactory(c -> new SimpleStringProperty(texto(c.getValue().mtbfHoras())));
        colDisponibilidad.setCellValueFactory(c -> new SimpleStringProperty(texto(c.getValue().disponibilidad())));
        tablaIndicadores.setRowFactory(t -> new FilaIndicador());

        txtBuscar.textProperty().addListener((o, a, n) -> aplicarFiltro(n));

        var periodo = servicio.periodoPorDefecto();
        dpDesde.setValue(periodo[0]);
        dpHasta.setValue(periodo[1]);
        onGenerar();
    }

    @FXML
    private void onGenerar() {
        try {
            reporte = servicio.generar(dpDesde.getValue(), dpHasta.getValue(), usuario);
            filtrados = new FilteredList<>(FXCollections.observableArrayList(reporte.nodos()));
            tablaIndicadores.setItems(filtrados);
            aplicarFiltro(txtBuscar.getText());
            lblDisponibilidad.setText("Disponibilidad: " + texto(reporte.disponibilidad()) + " %");
            lblMTTR.setText("MTTR: " + texto(reporte.mttrHoras()) + " h");
            lblMTBF.setText("MTBF: " + texto(reporte.mtbfHoras()) + " h");
            lblFallas.setText(reporte.totalFallas() + " falla(s) en " + reporte.nodos().size() + " nodos; "
                    + reporte.nodosBajoMeta() + " bajo la meta");
            mensaje("", false);
        } catch (NegocioException e) {
            mensaje(e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo generar el reporte.", e);
        }
    }

    @FXML
    private void onExportar() {
        if (reporte == null) {
            mensaje("Primero genere el reporte.", true);
            return;
        }
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar reporte");
        selector.setInitialFileName("reporte_confiabilidad_" + reporte.desde() + "_" + reporte.hasta() + ".csv");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (Excel)", "*.csv"));
        File archivo = selector.showSaveDialog(tablaIndicadores.getScene().getWindow());
        if (archivo == null) {
            return;
        }
        try {
            // BOM para que Excel reconozca las tildes en UTF-8
            Files.writeString(archivo.toPath(), "﻿" + servicio.aCsv(reporte), StandardCharsets.UTF_8);
            mensaje("Reporte exportado en " + archivo.getName() + ".", false);
        } catch (IOException e) {
            Navegacion.mostrarError("No se pudo guardar el archivo.", e);
        }
    }

    private void aplicarFiltro(String texto) {
        if (filtrados == null) {
            return;
        }
        String t = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
        filtrados.setPredicate(n -> t.isEmpty() || n.codigo().toLowerCase(Locale.ROOT).contains(t)
                || n.nombre().toLowerCase(Locale.ROOT).contains(t));
    }

    private static String texto(BigDecimal v) {
        return v == null ? "—" : v.toPlainString();
    }

    private void mensaje(String texto, boolean error) {
        lblMensaje.setText(texto);
        lblMensaje.getStyleClass().removeAll("mensaje-error", "mensaje-ok");
        lblMensaje.getStyleClass().add(error ? "mensaje-error" : "mensaje-ok");
    }

    /** Resalta en rojo los nodos bajo la meta y en amarillo los que tuvieron fallas. */
    private static class FilaIndicador extends TableRow<IndicadorNodo> {
        @Override
        protected void updateItem(IndicadorNodo n, boolean vacio) {
            super.updateItem(n, vacio);
            getStyleClass().removeAll("fila-critica", "fila-alerta");
            if (!vacio && n != null) {
                if (!n.cumpleMeta()) {
                    getStyleClass().add("fila-critica");
                } else if (n.fallas() > 0) {
                    getStyleClass().add("fila-alerta");
                }
            }
        }
    }
}
