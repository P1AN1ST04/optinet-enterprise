package edu.uni.optinet.controlador;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

import edu.uni.optinet.datos.impl.OrdenTrabajoDAOImpl;
import edu.uni.optinet.datos.impl.RepuestoDAOImpl;
import edu.uni.optinet.modelo.MovimientoInventario;
import edu.uni.optinet.modelo.OrdenTrabajo;
import edu.uni.optinet.modelo.Repuesto;
import edu.uni.optinet.modelo.Usuario;
import edu.uni.optinet.servicio.InventarioService;
import edu.uni.optinet.servicio.NegocioException;
import edu.uni.optinet.servicio.Sesion;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

/**
 * Controlador de Inventario.fxml: stock con alertas de reposición, historial de
 * movimientos y registro de entradas y salidas (salida solo con OT abierta).
 */
public class InventarioController implements Initializable {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cboFamilia;
    @FXML private Label lblResumen, lblHistorial, lblRepuesto, lblMensaje, lblOT, lblGuia, lblSerie;

    @FXML private TableView<Repuesto> tablaRepuestos;
    @FXML private TableColumn<Repuesto, String> colCodigo, colDescripcion, colFamilia, colAlerta;
    @FXML private TableColumn<Repuesto, Integer> colStock, colMinimo, colReorden;

    @FXML private TableView<MovimientoInventario> tablaMovimientos;
    @FXML private TableColumn<MovimientoInventario, String> colMovFecha, colMovTipo, colMovReferencia,
            colMovSerie, colMovUsuario;
    @FXML private TableColumn<MovimientoInventario, Integer> colMovCantidad;

    @FXML private RadioButton rbSalida, rbEntrada;
    @FXML private ComboBox<OrdenTrabajo> cboOT;
    @FXML private TextField txtGuia, txtCantidad, txtSerie, txtLote, txtObservacion;
    @FXML private Button btnRegistrar;

    private final InventarioService servicio =
            new InventarioService(new RepuestoDAOImpl(), new OrdenTrabajoDAOImpl());
    private Usuario usuario;
    private Repuesto seleccionado;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        usuario = Sesion.usuarioRequerido();

        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigoParte"));
        colDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colFamilia.setCellValueFactory(new PropertyValueFactory<>("familia"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stockActual"));
        colMinimo.setCellValueFactory(new PropertyValueFactory<>("stockMinimo"));
        colReorden.setCellValueFactory(new PropertyValueFactory<>("puntoReorden"));
        colAlerta.setCellValueFactory(new PropertyValueFactory<>("alerta"));
        tablaRepuestos.setRowFactory(t -> new FilaRepuesto());
        tablaRepuestos.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, nuevo) -> seleccionar(nuevo));

        colMovFecha.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().fecha() == null ? "" : c.getValue().fecha().format(FORMATO)));
        colMovTipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().tipo()));
        colMovCantidad.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().cantidad()));
        colMovReferencia.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().referencia()));
        colMovSerie.setCellValueFactory(c -> new SimpleStringProperty(serieLote(c.getValue())));
        colMovUsuario.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().usuario()));

        cboFamilia.setItems(FXCollections.observableArrayList(Repuesto.FAMILIAS));
        rbSalida.selectedProperty().addListener((obs, a, b) -> actualizarTipo());

        if (!servicio.puedeRegistrar(usuario)) {
            btnRegistrar.setDisable(true);
            mensaje("Su perfil solo permite consultar el inventario.", false);
        }
        cargarOrdenes();
        cargarTabla();
        actualizarTipo();
    }

    private void cargarTabla() {
        try {
            List<Repuesto> lista = servicio.buscar(txtBuscar.getText(), cboFamilia.getValue());
            tablaRepuestos.setItems(FXCollections.observableArrayList(lista));
            long alertas = lista.stream().filter(r -> !Repuesto.ALERTA_NORMAL.equals(r.getAlerta())).count();
            lblResumen.setText(lista.size() + " repuesto(s) · " + alertas + " con alerta de reposición");
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo cargar el inventario.", e);
        }
    }

    private void cargarOrdenes() {
        try {
            cboOT.setItems(FXCollections.observableArrayList(servicio.ordenesAbiertas()));
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudieron cargar las órdenes de trabajo abiertas.", e);
        }
    }

    private void seleccionar(Repuesto r) {
        seleccionado = r;
        if (r == null) {
            lblRepuesto.setText("Seleccione un repuesto de la tabla.");
            tablaMovimientos.getItems().clear();
            return;
        }
        lblRepuesto.setText(r.getCodigoParte() + "\n" + r.getDescripcion() + "\nStock actual: "
                + r.getStockActual() + " " + r.getUnidadMedida());
        lblHistorial.setText("Historial de movimientos de " + r.getCodigoParte());
        try {
            tablaMovimientos.setItems(FXCollections.observableArrayList(servicio.historial(r)));
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo cargar el historial de movimientos.", e);
        }
    }

    private void actualizarTipo() {
        boolean salida = rbSalida.isSelected();
        cboOT.setDisable(!salida);
        lblOT.setDisable(!salida);
        txtSerie.setDisable(!salida);
        lblSerie.setDisable(!salida);
        txtGuia.setDisable(salida);
        lblGuia.setDisable(salida);
        btnRegistrar.setText(salida ? "Registrar salida" : "Registrar entrada");
    }

    @FXML
    private void onFiltrar() {
        cargarTabla();
    }

    @FXML
    private void onLimpiarFiltros() {
        txtBuscar.clear();
        cboFamilia.getSelectionModel().clearSelection();
        cargarTabla();
    }

    @FXML
    private void onRegistrar() {
        int id = seleccionado == null ? -1 : seleccionado.getIdRepuesto();
        try {
            int stock;
            if (rbSalida.isSelected()) {
                stock = servicio.registrarSalida(seleccionado, txtCantidad.getText(), cboOT.getValue(),
                        txtSerie.getText(), txtLote.getText(), txtObservacion.getText(), usuario);
            } else {
                stock = servicio.registrarEntrada(seleccionado, txtCantidad.getText(), txtGuia.getText(),
                        txtLote.getText(), txtObservacion.getText(), usuario);
            }
            limpiarFormulario();
            cargarTabla();
            tablaRepuestos.getItems().stream().filter(r -> r.getIdRepuesto() == id).findFirst()
                    .ifPresent(r -> tablaRepuestos.getSelectionModel().select(r));
            mensaje("Movimiento registrado. Stock actual: " + stock + ".", false);
        } catch (NegocioException e) {
            mensaje(e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("Ocurrió un error al registrar el movimiento.", e);
        }
    }

    private void limpiarFormulario() {
        txtCantidad.clear();
        txtSerie.clear();
        txtLote.clear();
        txtGuia.clear();
        txtObservacion.clear();
        cboOT.getSelectionModel().clearSelection();
    }

    private void mensaje(String texto, boolean error) {
        lblMensaje.setText(texto);
        lblMensaje.getStyleClass().removeAll("mensaje-error", "mensaje-ok");
        lblMensaje.getStyleClass().add(error ? "mensaje-error" : "mensaje-ok");
    }

    private static String serieLote(MovimientoInventario m) {
        if (m.numeroSerie() != null) {
            return m.numeroSerie();
        }
        return m.numeroLote() == null ? "" : m.numeroLote();
    }

    /** Filas en rojo si están bajo el mínimo y en ámbar si hay que reordenar. */
    private static final class FilaRepuesto extends TableRow<Repuesto> {
        @Override
        protected void updateItem(Repuesto r, boolean vacio) {
            super.updateItem(r, vacio);
            getStyleClass().removeAll("fila-critica", "fila-alerta");
            if (!vacio && r != null) {
                if (Repuesto.ALERTA_STOCK_BAJO.equals(r.getAlerta())) {
                    getStyleClass().add("fila-critica");
                } else if (Repuesto.ALERTA_REORDEN.equals(r.getAlerta())) {
                    getStyleClass().add("fila-alerta");
                }
            }
        }
    }
}
