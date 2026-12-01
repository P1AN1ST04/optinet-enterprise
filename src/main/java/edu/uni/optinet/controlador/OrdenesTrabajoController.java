package edu.uni.optinet.controlador;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

import edu.uni.optinet.datos.impl.OrdenTrabajoDAOImpl;
import edu.uni.optinet.modelo.Cuadrilla;
import edu.uni.optinet.modelo.EstadoSLA;
import edu.uni.optinet.modelo.OrdenTrabajo;
import edu.uni.optinet.modelo.Usuario;
import edu.uni.optinet.servicio.NegocioException;
import edu.uni.optinet.servicio.OrdenTrabajoService;
import edu.uni.optinet.servicio.Sesion;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

/**
 * Controlador de OrdenesTrabajo.fxml: listado con semáforo SLA, creación,
 * asignación de cuadrilla, avance de estados y cierre de la OT.
 */
public class OrdenesTrabajoController implements Initializable {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private ComboBox<String> cboFiltroEstado;
    @FXML private CheckBox chkSoloAbiertas;
    @FXML private Label lblTotal;

    @FXML private TableView<OrdenTrabajo> tablaOT;
    @FXML private TableColumn<OrdenTrabajo, String> colCodigo, colNodo, colTipo, colPrioridad, colEstado,
            colCuadrilla, colLimite, colSLA;

    @FXML private TabPane tabs;
    @FXML private Tab tabGestion, tabNueva;
    @FXML private Label lblDetalleTitulo, lblDetalle, lblMensajeGestion, lblMensajeNueva;
    @FXML private ComboBox<Cuadrilla> cboAsignarCuadrilla, cboCuadrilla;
    @FXML private Button btnAsignar, btnIniciar, btnEspera, btnCancelar, btnCerrar, btnCrear;
    @FXML private TextArea txtDiagnostico, txtDescripcion;
    @FXML private TextField txtNodo;
    @FXML private ComboBox<String> cboTipo, cboPrioridad;

    private final OrdenTrabajoService servicio = new OrdenTrabajoService(new OrdenTrabajoDAOImpl());
    private Usuario usuario;
    private OrdenTrabajo seleccionada;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        usuario = Sesion.usuarioRequerido();

        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colNodo.setCellValueFactory(new PropertyValueFactory<>("codigoNodo"));
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colPrioridad.setCellValueFactory(new PropertyValueFactory<>("prioridad"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colCuadrilla.setCellValueFactory(new PropertyValueFactory<>("cuadrilla"));
        colLimite.setCellValueFactory(c -> new SimpleStringProperty(formatear(c.getValue().getFechaLimiteSLA())));
        colSLA.setCellValueFactory(c -> new SimpleStringProperty(servicio.estadoSLA(c.getValue()).getTexto()));
        tablaOT.setRowFactory(t -> new FilaOT());
        tablaOT.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, nueva) -> mostrarDetalle(nueva));

        cboFiltroEstado.setItems(FXCollections.observableArrayList(OrdenTrabajo.ESTADOS));
        cboTipo.setItems(FXCollections.observableArrayList(OrdenTrabajo.TIPOS));
        cboPrioridad.setItems(FXCollections.observableArrayList(OrdenTrabajo.PRIORIDADES));

        if (!servicio.puedeCrear(usuario)) {
            tabs.getTabs().remove(tabNueva);
        }
        try {
            List<Cuadrilla> cuadrillas = servicio.listarCuadrillas();
            cboCuadrilla.setItems(FXCollections.observableArrayList(cuadrillas));
            cboAsignarCuadrilla.setItems(FXCollections.observableArrayList(cuadrillas));
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudieron cargar las cuadrillas.", e);
        }
        cargarTabla();
        mostrarDetalle(null);
    }

    private void cargarTabla() {
        try {
            List<OrdenTrabajo> lista = servicio.listar(usuario, cboFiltroEstado.getValue(), chkSoloAbiertas.isSelected());
            tablaOT.setItems(FXCollections.observableArrayList(lista));
            lblTotal.setText(lista.size() + " orden(es)");
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo cargar la lista de órdenes de trabajo.", e);
        }
    }

    private void mostrarDetalle(OrdenTrabajo ot) {
        seleccionada = ot;
        txtDiagnostico.clear();
        lblMensajeGestion.setText("");
        boolean abierta = ot != null && ot.estaAbierta();
        boolean gestiona = servicio.puedeGestionar(usuario);
        boolean avanza = ot != null && servicio.puedeAvanzar(usuario, ot);

        btnAsignar.setDisable(!abierta || !gestiona);
        cboAsignarCuadrilla.setDisable(!abierta || !gestiona);
        btnIniciar.setDisable(!abierta || !avanza);
        btnEspera.setDisable(!abierta || !avanza);
        btnCancelar.setDisable(!abierta || !gestiona);
        btnCerrar.setDisable(!abierta || !gestiona);
        txtDiagnostico.setDisable(!abierta || !gestiona);

        if (ot == null) {
            lblDetalleTitulo.setText("Seleccione una OT");
            lblDetalle.setText("Haga clic en una fila de la tabla para ver su detalle.");
            cboAsignarCuadrilla.getSelectionModel().clearSelection();
            return;
        }
        lblDetalleTitulo.setText(ot.getCodigo() + " · " + ot.getEstado());
        StringBuilder sb = new StringBuilder()
                .append("Nodo: ").append(ot.getCodigoNodo()).append(" - ").append(ot.getNombreNodo()).append('\n')
                .append("Tipo: ").append(ot.getTipo()).append("   Prioridad: ").append(ot.getPrioridad()).append('\n')
                .append("Creada: ").append(formatear(ot.getFechaCreacion())).append('\n')
                .append("Límite SLA: ").append(formatear(ot.getFechaLimiteSLA()))
                .append(" (").append(servicio.estadoSLA(ot).getTexto()).append(")\n")
                .append("Descripción: ").append(ot.getDescripcion());
        if (ot.getDiagnostico() != null) {
            sb.append("\nDiagnóstico: ").append(ot.getDiagnostico())
              .append("\nCerrada: ").append(formatear(ot.getFechaCierre()));
        }
        lblDetalle.setText(sb.toString());
        cboAsignarCuadrilla.getSelectionModel().select(
                cboAsignarCuadrilla.getItems().stream()
                        .filter(c -> ot.getIdCuadrilla() != null && c.idCuadrilla() == ot.getIdCuadrilla())
                        .findFirst().orElse(null));
        tabs.getSelectionModel().select(tabGestion);
    }

    @FXML
    private void onActualizar() {
        cargarTabla();
    }

    @FXML
    private void onLimpiarFiltros() {
        cboFiltroEstado.getSelectionModel().clearSelection();
        chkSoloAbiertas.setSelected(true);
        cargarTabla();
    }

    @FXML
    private void onCrear() {
        try {
            servicio.crear(txtNodo.getText(), cboTipo.getValue(), cboPrioridad.getValue(),
                    txtDescripcion.getText(), cboCuadrilla.getValue(), usuario);
            txtNodo.clear();
            txtDescripcion.clear();
            cboTipo.getSelectionModel().clearSelection();
            cboPrioridad.getSelectionModel().clearSelection();
            cboCuadrilla.getSelectionModel().clearSelection();
            cargarTabla();
            mensaje(lblMensajeNueva, "Orden de trabajo creada.", false);
        } catch (NegocioException e) {
            mensaje(lblMensajeNueva, e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("Ocurrió un error al crear la orden de trabajo.", e);
        }
    }

    @FXML
    private void onAsignar() {
        ejecutar(() -> servicio.asignarCuadrilla(seleccionada, cboAsignarCuadrilla.getValue(), usuario),
                "Cuadrilla asignada.");
    }

    @FXML
    private void onIniciar() {
        ejecutar(() -> servicio.cambiarEstado(seleccionada, OrdenTrabajo.EN_PROCESO, usuario), "Trabajo iniciado.");
    }

    @FXML
    private void onEspera() {
        ejecutar(() -> servicio.cambiarEstado(seleccionada, OrdenTrabajo.EN_ESPERA, usuario),
                "OT en espera de materiales.");
    }

    @FXML
    private void onCancelar() {
        if (seleccionada == null || !confirmar("¿Cancelar la orden " + seleccionada.getCodigo() + "?")) {
            return;
        }
        ejecutar(() -> servicio.cambiarEstado(seleccionada, OrdenTrabajo.CANCELADA, usuario), "OT cancelada.");
    }

    @FXML
    private void onCerrar() {
        if (seleccionada == null || !confirmar("¿Cerrar la orden " + seleccionada.getCodigo()
                + "? Quedará registrada con su firma.")) {
            return;
        }
        ejecutar(() -> servicio.cerrar(seleccionada, txtDiagnostico.getText(), usuario), "OT cerrada correctamente.");
    }

    /** Ejecuta una operación y recarga la tabla manteniendo la OT seleccionada. */
    private void ejecutar(Operacion op, String exito) {
        int id = seleccionada == null ? -1 : seleccionada.getIdOT();
        try {
            op.ejecutar();
            cargarTabla();
            tablaOT.getItems().stream().filter(o -> o.getIdOT() == id).findFirst()
                    .ifPresentOrElse(o -> tablaOT.getSelectionModel().select(o), () -> mostrarDetalle(null));
            mensaje(lblMensajeGestion, exito, false);
        } catch (NegocioException e) {
            mensaje(lblMensajeGestion, e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("Ocurrió un error al actualizar la orden de trabajo.", e);
        }
    }

    private static boolean confirmar(String texto) {
        return new Alert(Alert.AlertType.CONFIRMATION, texto, ButtonType.YES, ButtonType.NO)
                .showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static void mensaje(Label lbl, String texto, boolean error) {
        lbl.setText(texto);
        lbl.getStyleClass().removeAll("mensaje-error", "mensaje-ok");
        lbl.getStyleClass().add(error ? "mensaje-error" : "mensaje-ok");
    }

    private static String formatear(LocalDateTime fecha) {
        return fecha == null ? "" : fecha.format(FORMATO);
    }

    @FunctionalInterface
    private interface Operacion {
        void ejecutar() throws Exception;
    }

    /** Colorea la fila según el semáforo del SLA. */
    private final class FilaOT extends TableRow<OrdenTrabajo> {
        @Override
        protected void updateItem(OrdenTrabajo ot, boolean vacio) {
            super.updateItem(ot, vacio);
            getStyleClass().removeAll("fila-critica", "fila-alerta", "fila-ok");
            if (!vacio && ot != null) {
                EstadoSLA sla = servicio.estadoSLA(ot);
                if (sla == EstadoSLA.VENCIDO) {
                    getStyleClass().add("fila-critica");
                } else if (sla == EstadoSLA.POR_VENCER) {
                    getStyleClass().add("fila-alerta");
                }
            }
        }
    }
}
