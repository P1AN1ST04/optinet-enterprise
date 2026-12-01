package edu.uni.optinet.controlador;

import java.math.BigDecimal;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

import edu.uni.optinet.datos.impl.NodoDAOImpl;
import edu.uni.optinet.modelo.Nodo;
import edu.uni.optinet.modelo.Region;
import edu.uni.optinet.modelo.Usuario;
import edu.uni.optinet.servicio.NegocioException;
import edu.uni.optinet.servicio.NodoService;
import edu.uni.optinet.servicio.Sesion;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

/**
 * Controlador de Nodos.fxml: CRUD de estaciones base con el patrón de la Guía 06
 * (TableView sincronizado con el formulario). Las reglas están en NodoService.
 */
public class NodosController implements Initializable {

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<Region> cboFiltroRegion;
    @FXML private ComboBox<String> cboFiltroTecnologia;
    @FXML private Label lblTotal;

    @FXML private TableView<Nodo> tablaNodos;
    @FXML private TableColumn<Nodo, String> colCodigo, colNombre, colRegion, colTipo, colTecnologia, colEstado;
    @FXML private TableColumn<Nodo, BigDecimal> colAltura;

    @FXML private Label lblFormulario, lblMensaje;
    @FXML private TextField txtCodigo, txtNombre, txtLatitud, txtLongitud, txtAltitud, txtAltura;
    @FXML private ComboBox<Region> cboRegion;
    @FXML private ComboBox<String> cboTipo, cboTecnologia, cboEnergia, cboEstado;
    @FXML private DatePicker dpInstalacion;
    @FXML private Button btnNuevo, btnGuardar, btnBaja;

    private final NodoService servicio = new NodoService(new NodoDAOImpl());
    private Usuario usuario;
    private Nodo seleccionado;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        usuario = Sesion.usuarioRequerido();

        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colRegion.setCellValueFactory(new PropertyValueFactory<>("region"));
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipoNodo"));
        colTecnologia.setCellValueFactory(new PropertyValueFactory<>("tecnologia"));
        colAltura.setCellValueFactory(new PropertyValueFactory<>("alturaTorre"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        tablaNodos.setRowFactory(t -> new FilaNodo());
        tablaNodos.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, nuevo) -> mostrarEnFormulario(nuevo));

        cboFiltroTecnologia.setItems(FXCollections.observableArrayList(Nodo.TECNOLOGIAS));
        cboTipo.setItems(FXCollections.observableArrayList(Nodo.TIPOS));
        cboTecnologia.setItems(FXCollections.observableArrayList(Nodo.TECNOLOGIAS));
        cboEnergia.setItems(FXCollections.observableArrayList(Nodo.ENERGIAS));
        cboEstado.setItems(FXCollections.observableArrayList(Nodo.ESTADOS));

        boolean editable = servicio.puedeEditar(usuario);
        btnNuevo.setDisable(!editable);
        btnGuardar.setDisable(!editable);
        btnBaja.setDisable(!editable);
        if (!editable) {
            lblMensaje.setText("Su perfil solo permite consultar los nodos.");
        }

        try {
            List<Region> regiones = servicio.listarRegiones();
            cboFiltroRegion.setItems(FXCollections.observableArrayList(regiones));
            cboRegion.setItems(FXCollections.observableArrayList(regiones));
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudieron cargar las regiones.", e);
        }
        cargarTabla();
        onNuevo();
    }

    private void cargarTabla() {
        try {
            Region region = cboFiltroRegion.getValue();
            List<Nodo> nodos = servicio.buscar(txtBuscar.getText(),
                    region == null ? null : region.idRegion(), cboFiltroTecnologia.getValue());
            tablaNodos.setItems(FXCollections.observableArrayList(nodos));
            lblTotal.setText(nodos.size() + " nodo(s)");
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo cargar la lista de nodos.", e);
        }
    }

    private void mostrarEnFormulario(Nodo n) {
        seleccionado = n;
        if (n == null) {
            return;
        }
        lblFormulario.setText("Editar " + n.getCodigo());
        txtCodigo.setText(n.getCodigo());
        txtNombre.setText(n.getNombre());
        cboRegion.getSelectionModel().select(buscarRegion(n.getIdRegion()));
        cboTipo.setValue(n.getTipoNodo());
        cboTecnologia.setValue(n.getTecnologia());
        txtLatitud.setText(texto(n.getLatitud()));
        txtLongitud.setText(texto(n.getLongitud()));
        txtAltitud.setText(texto(n.getAltitud()));
        txtAltura.setText(texto(n.getAlturaTorre()));
        cboEnergia.setValue(n.getTipoEnergia());
        cboEstado.setValue(n.getEstado());
        dpInstalacion.setValue(n.getFechaInstalacion());
    }

    @FXML
    private void onFiltrar() {
        cargarTabla();
    }

    @FXML
    private void onLimpiarFiltros() {
        txtBuscar.clear();
        cboFiltroRegion.getSelectionModel().clearSelection();
        cboFiltroTecnologia.getSelectionModel().clearSelection();
        cargarTabla();
    }

    @FXML
    private void onNuevo() {
        seleccionado = null;
        tablaNodos.getSelectionModel().clearSelection();
        lblFormulario.setText("Nuevo nodo");
        txtCodigo.clear();
        txtNombre.clear();
        cboRegion.getSelectionModel().clearSelection();
        cboTipo.getSelectionModel().clearSelection();
        cboTecnologia.getSelectionModel().clearSelection();
        txtLatitud.clear();
        txtLongitud.clear();
        txtAltitud.clear();
        txtAltura.clear();
        cboEnergia.getSelectionModel().clearSelection();
        cboEstado.setValue(Nodo.ESTADO_ACTIVO);
        dpInstalacion.setValue(null);
    }

    @FXML
    private void onGuardar() {
        try {
            Nodo n = leerFormulario();
            boolean nuevo = n.getIdNodo() == 0;
            servicio.guardar(n, usuario);
            cargarTabla();
            onNuevo();
            mostrarMensaje(nuevo ? "Nodo registrado correctamente." : "Cambios guardados.", false);
        } catch (NegocioException e) {
            mostrarMensaje(e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("Ocurrió un error al guardar el nodo.", e);
        }
    }

    @FXML
    private void onDarDeBaja() {
        if (seleccionado == null) {
            mostrarMensaje("Seleccione un nodo de la tabla.", true);
            return;
        }
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Dar de baja el nodo " + seleccionado.getCodigo() + "? Dejará de aparecer en el sistema.",
                ButtonType.YES, ButtonType.NO);
        if (confirmar.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            servicio.darDeBaja(seleccionado, usuario);
            cargarTabla();
            onNuevo();
            mostrarMensaje("Nodo dado de baja.", false);
        } catch (NegocioException e) {
            mostrarMensaje(e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("Ocurrió un error al dar de baja el nodo.", e);
        }
    }

    private Nodo leerFormulario() throws NegocioException {
        Nodo n = new Nodo();
        n.setIdNodo(seleccionado == null ? 0 : seleccionado.getIdNodo());
        n.setCodigo(txtCodigo.getText());
        n.setNombre(txtNombre.getText());
        Region region = cboRegion.getValue();
        n.setIdRegion(region == null ? 0 : region.idRegion());
        n.setTipoNodo(cboTipo.getValue());
        n.setTecnologia(cboTecnologia.getValue());
        n.setLatitud(decimal(txtLatitud, "La latitud"));
        n.setLongitud(decimal(txtLongitud, "La longitud"));
        n.setAltitud(decimal(txtAltitud, "La altitud"));
        n.setAlturaTorre(decimal(txtAltura, "La altura de la torre"));
        n.setTipoEnergia(cboEnergia.getValue());
        n.setEstado(cboEstado.getValue());
        n.setFechaInstalacion(dpInstalacion.getValue());
        return n;
    }

    /** Convierte el texto del campo a número; vacío = null. */
    private static BigDecimal decimal(TextField campo, String nombre) throws NegocioException {
        String t = campo.getText() == null ? "" : campo.getText().trim().replace(',', '.');
        if (t.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(t);
        } catch (NumberFormatException e) {
            throw new NegocioException(nombre + " debe ser un número.");
        }
    }

    private Region buscarRegion(int idRegion) {
        return cboRegion.getItems().stream().filter(r -> r.idRegion() == idRegion).findFirst().orElse(null);
    }

    private static String texto(BigDecimal valor) {
        return valor == null ? "" : valor.stripTrailingZeros().toPlainString();
    }

    private void mostrarMensaje(String mensaje, boolean error) {
        lblMensaje.setText(mensaje);
        lblMensaje.getStyleClass().removeAll("mensaje-error", "mensaje-ok");
        lblMensaje.getStyleClass().add(error ? "mensaje-error" : "mensaje-ok");
    }

    /** Colorea la fila según el estado operativo del nodo. */
    private static final class FilaNodo extends TableRow<Nodo> {
        @Override
        protected void updateItem(Nodo nodo, boolean vacio) {
            super.updateItem(nodo, vacio);
            getStyleClass().removeAll("fila-critica", "fila-alerta");
            if (!vacio && nodo != null) {
                if (Nodo.ESTADO_FUERA_SERVICIO.equals(nodo.getEstado())) {
                    getStyleClass().add("fila-critica");
                } else if (Nodo.ESTADO_MANTENIMIENTO.equals(nodo.getEstado())) {
                    getStyleClass().add("fila-alerta");
                }
            }
        }
    }
}
