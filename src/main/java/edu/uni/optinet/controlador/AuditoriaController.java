package edu.uni.optinet.controlador;

import java.math.BigDecimal;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

import edu.uni.optinet.datos.impl.AuditoriaDAOImpl;
import edu.uni.optinet.modelo.RegistroAuditoria;
import edu.uni.optinet.modelo.Usuario;
import edu.uni.optinet.servicio.AuditoriaService;
import edu.uni.optinet.servicio.NegocioException;
import edu.uni.optinet.servicio.Sesion;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

/**
 * Controlador de Auditoria.fxml (solo Administrador): log de INSERT/UPDATE/DELETE
 * registrado por los triggers, MTTR promedio y desbloqueo de cuentas.
 */
public class AuditoriaController implements Initializable {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @FXML private ComboBox<String> cboTabla;
    @FXML private Label lblMTTR, lblTotal, lblMensaje;
    @FXML private TableView<RegistroAuditoria> tablaAuditoria;
    @FXML private TableColumn<RegistroAuditoria, String> colFecha, colTabla, colOperacion, colRegistro, colUsuario;
    @FXML private TextArea txtDetalle;
    @FXML private ListView<Usuario> listaBloqueados;

    private final AuditoriaService servicio = new AuditoriaService(new AuditoriaDAOImpl());
    private Usuario usuario;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        usuario = Sesion.usuarioRequerido();

        colFecha.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().fecha() == null ? "" : c.getValue().fecha().format(FORMATO)));
        colTabla.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().tabla()));
        colOperacion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().operacion()));
        colRegistro.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().idRegistro()));
        colUsuario.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().usuario()));
        tablaAuditoria.getSelectionModel().selectedItemProperty().addListener((o, a, r) -> mostrarDetalle(r));

        listaBloqueados.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(Usuario u, boolean vacio) {
                super.updateItem(u, vacio);
                setText(vacio || u == null ? null : u.getNombreUsuario() + " — " + u.getRol().getNombre());
            }
        });

        cboTabla.setItems(FXCollections.observableArrayList(AuditoriaService.TABLAS));
        cargarTodo();
    }

    private void cargarTodo() {
        try {
            List<RegistroAuditoria> registros = servicio.listar(cboTabla.getValue(), usuario);
            tablaAuditoria.setItems(FXCollections.observableArrayList(registros));
            lblTotal.setText(registros.size() + " registro(s) (últimos 300)");
            listaBloqueados.setItems(FXCollections.observableArrayList(servicio.listarBloqueados(usuario)));
            BigDecimal mttr = servicio.mttrPromedioHoras();
            lblMTTR.setText(mttr == null ? "MTTR: sin datos" : "MTTR promedio (correctivas): " + mttr + " h");
        } catch (NegocioException e) {
            mensaje(e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo cargar la auditoría.", e);
        }
    }

    private void mostrarDetalle(RegistroAuditoria r) {
        if (r == null) {
            txtDetalle.clear();
            return;
        }
        txtDetalle.setText("Antes:\n" + (r.valoresAnteriores() == null ? "(sin datos)" : r.valoresAnteriores())
                + "\n\nDespués:\n" + (r.valoresNuevos() == null ? "(sin datos)" : r.valoresNuevos()));
    }

    @FXML private void onActualizar() { cargarTodo(); }

    @FXML
    private void onLimpiar() {
        cboTabla.getSelectionModel().clearSelection();
        cargarTodo();
    }

    @FXML
    private void onDesbloquear() {
        Usuario bloqueado = listaBloqueados.getSelectionModel().getSelectedItem();
        try {
            servicio.desbloquear(bloqueado, usuario);
            cargarTodo();
            mensaje("Cuenta " + bloqueado.getNombreUsuario() + " desbloqueada.", false);
        } catch (NegocioException e) {
            mensaje(e.getMessage(), true);
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo desbloquear la cuenta.", e);
        }
    }

    private void mensaje(String texto, boolean error) {
        lblMensaje.setText(texto);
        lblMensaje.getStyleClass().removeAll("mensaje-error", "mensaje-ok");
        lblMensaje.getStyleClass().add(error ? "mensaje-error" : "mensaje-ok");
    }
}
