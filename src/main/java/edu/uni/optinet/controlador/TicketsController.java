package edu.uni.optinet.controlador;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

import edu.uni.optinet.datos.impl.OrdenTrabajoDAOImpl;
import edu.uni.optinet.datos.impl.TicketDAOImpl;
import edu.uni.optinet.modelo.EstadoSLA;
import edu.uni.optinet.modelo.Ticket;
import edu.uni.optinet.modelo.Usuario;
import edu.uni.optinet.servicio.NegocioException;
import edu.uni.optinet.servicio.Sesion;
import edu.uni.optinet.servicio.TicketService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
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
 * Controlador de Tickets.fxml: consola del NOC con semáforo SLA, registro de
 * incidencias, cambio de estado y despacho de la OT correctiva.
 */
public class TicketsController implements Initializable {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private ComboBox<String> cboFiltroSeveridad, cboSeveridad;
    @FXML private CheckBox chkSoloAbiertos;
    @FXML private Label lblResumen, lblDetalleTitulo, lblDetalle, lblMensajeGestion, lblMensajeNuevo;
    @FXML private TableView<Ticket> tablaTickets;
    @FXML private TableColumn<Ticket, String> colCodigo, colSeveridad, colNodo, colTitulo, colEstado, colVence, colSLA;
    @FXML private TabPane tabs;
    @FXML private Tab tabGestion, tabNuevo;
    @FXML private Button btnAtender, btnEscalar, btnResolver, btnCerrar, btnGenerarOT, btnRegistrar;
    @FXML private ComboBox<edu.uni.optinet.modelo.Cuadrilla> cboCuadrilla;
    @FXML private TextField txtNodo, txtTitulo;
    @FXML private TextArea txtDescripcion;

    private final TicketService servicio = new TicketService(new TicketDAOImpl(), new OrdenTrabajoDAOImpl());
    private Usuario usuario;
    private Ticket seleccionado;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        usuario = Sesion.usuarioRequerido();

        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colSeveridad.setCellValueFactory(new PropertyValueFactory<>("severidad"));
        colNodo.setCellValueFactory(new PropertyValueFactory<>("codigoNodo"));
        colTitulo.setCellValueFactory(new PropertyValueFactory<>("titulo"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colVence.setCellValueFactory(c -> new SimpleStringProperty(formatear(c.getValue().getFechaVencimientoSLA())));
        colSLA.setCellValueFactory(c -> new SimpleStringProperty(servicio.estadoSLA(c.getValue()).getTexto()));
        tablaTickets.setRowFactory(t -> new FilaTicket());
        tablaTickets.getSelectionModel().selectedItemProperty().addListener((o, a, n) -> mostrarDetalle(n));

        cboFiltroSeveridad.setItems(FXCollections.observableArrayList(Ticket.SEVERIDADES));
        cboSeveridad.setItems(FXCollections.observableArrayList(Ticket.SEVERIDADES));

        boolean opera = servicio.puedeOperar(usuario);
        if (!opera) {
            tabs.getTabs().remove(tabNuevo);
        }
        try {
            cboCuadrilla.setItems(FXCollections.observableArrayList(servicio.listarCuadrillas()));
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudieron cargar las cuadrillas.", e);
        }
        cargarTabla();
        mostrarDetalle(null);
    }

    private void cargarTabla() {
        try {
            List<Ticket> lista = servicio.listar(cboFiltroSeveridad.getValue(), chkSoloAbiertos.isSelected());
            tablaTickets.setItems(FXCollections.observableArrayList(lista));
            long vencidos = lista.stream().filter(t -> servicio.estadoSLA(t) == EstadoSLA.VENCIDO).count();
            long p1 = lista.stream().filter(t -> "P1".equals(t.getSeveridad()) && t.estaAbierto()).count();
            lblResumen.setText(lista.size() + " ticket(s) · " + p1 + " P1 abiertos · " + vencidos + " vencidos");
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo cargar la lista de tickets.", e);
        }
    }

    private void mostrarDetalle(Ticket t) {
        seleccionado = t;
        lblMensajeGestion.setText("");
        boolean abierto = t != null && t.estaAbierto();
        boolean opera = servicio.puedeOperar(usuario);
        btnAtender.setDisable(!abierto || !opera || Ticket.EN_ATENCION.equals(t.getEstado()));
        btnEscalar.setDisable(!abierto || !opera || Ticket.ESCALADO.equals(t.getEstado()));
        btnResolver.setDisable(!abierto || !opera);
        btnCerrar.setDisable(t == null || !opera || !Ticket.RESUELTO.equals(t.getEstado()));
        btnGenerarOT.setDisable(!abierto || !opera);
        cboCuadrilla.setDisable(!abierto || !opera);

        if (t == null) {
            lblDetalleTitulo.setText("Seleccione un ticket");
            lblDetalle.setText("Haga clic en una fila de la tabla para ver su detalle.");
            return;
        }
        lblDetalleTitulo.setText(t.getCodigo() + " · " + t.getSeveridad() + " · " + t.getEstado());
        lblDetalle.setText("Nodo: " + t.getCodigoNodo() + "\n"
                + "Título: " + t.getTitulo() + "\n"
                + "Apertura: " + formatear(t.getFechaApertura()) + "\n"
                + "Vence SLA: " + formatear(t.getFechaVencimientoSLA())
                + " (" + servicio.estadoSLA(t).getTexto() + ")\n"
                + "Registrado por: " + t.getRegistradoPor()
                + (t.getDescripcion() == null ? "" : "\nDescripción: " + t.getDescripcion()));
        tabs.getSelectionModel().select(tabGestion);
    }

    @FXML private void onActualizar() { cargarTabla(); }

    @FXML
    private void onLimpiarFiltros() {
        cboFiltroSeveridad.getSelectionModel().clearSelection();
        chkSoloAbiertos.setSelected(true);
        cargarTabla();
    }

    @FXML private void onAtender() { cambiarEstado(Ticket.EN_ATENCION, "Ticket en atención."); }
    @FXML private void onEscalar() { cambiarEstado(Ticket.ESCALADO, "Ticket escalado al especialista."); }
    @FXML private void onResolver() { cambiarEstado(Ticket.RESUELTO, "Ticket resuelto."); }
    @FXML private void onCerrar() { cambiarEstado(Ticket.CERRADO, "Ticket cerrado."); }

    private void cambiarEstado(String estado, String exito) {
        int id = seleccionado == null ? -1 : seleccionado.getIdTicket();
        try {
            servicio.cambiarEstado(seleccionado, estado, usuario);
            recargarYSeleccionar(id);
            mensaje(lblMensajeGestion, exito, false);
        } catch (NegocioException e) {
            mensaje(lblMensajeGestion, e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("Ocurrió un error al actualizar el ticket.", e);
        }
    }

    @FXML
    private void onGenerarOT() {
        int id = seleccionado == null ? -1 : seleccionado.getIdTicket();
        try {
            servicio.generarOrden(seleccionado, cboCuadrilla.getValue(), usuario);
            cboCuadrilla.getSelectionModel().clearSelection();
            recargarYSeleccionar(id);
            mensaje(lblMensajeGestion, "OT correctiva generada. Revísela en el módulo Órdenes de Trabajo.", false);
        } catch (NegocioException e) {
            mensaje(lblMensajeGestion, e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("Ocurrió un error al generar la orden de trabajo.", e);
        }
    }

    @FXML
    private void onRegistrar() {
        try {
            servicio.registrar(txtNodo.getText(), txtTitulo.getText(), txtDescripcion.getText(),
                    cboSeveridad.getValue(), usuario);
            txtNodo.clear();
            txtTitulo.clear();
            txtDescripcion.clear();
            cboSeveridad.getSelectionModel().clearSelection();
            cargarTabla();
            mensaje(lblMensajeNuevo, "Ticket registrado.", false);
        } catch (NegocioException e) {
            mensaje(lblMensajeNuevo, e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("Ocurrió un error al registrar el ticket.", e);
        }
    }

    private void recargarYSeleccionar(int id) {
        cargarTabla();
        tablaTickets.getItems().stream().filter(t -> t.getIdTicket() == id).findFirst()
                .ifPresentOrElse(t -> tablaTickets.getSelectionModel().select(t), () -> mostrarDetalle(null));
    }

    private static void mensaje(Label lbl, String texto, boolean error) {
        lbl.setText(texto);
        lbl.getStyleClass().removeAll("mensaje-error", "mensaje-ok");
        lbl.getStyleClass().add(error ? "mensaje-error" : "mensaje-ok");
    }

    private static String formatear(LocalDateTime f) {
        return f == null ? "" : f.format(FORMATO);
    }

    /** Semáforo: rojo vencido, ámbar por vencer, verde en plazo. */
    private final class FilaTicket extends TableRow<Ticket> {
        @Override
        protected void updateItem(Ticket t, boolean vacio) {
            super.updateItem(t, vacio);
            getStyleClass().removeAll("fila-critica", "fila-alerta", "fila-ok");
            if (!vacio && t != null && t.estaAbierto()) {
                switch (servicio.estadoSLA(t)) {
                    case VENCIDO -> getStyleClass().add("fila-critica");
                    case POR_VENCER -> getStyleClass().add("fila-alerta");
                    default -> getStyleClass().add("fila-ok");
                }
            }
        }
    }
}
