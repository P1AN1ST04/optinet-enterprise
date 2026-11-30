package pe.edu.uni.optinet.controlador;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controlador de la vista de Login.
 * Solo maneja eventos de la UI y delega la autenticación a la capa de servicio
 * (AuthService, pendiente en OPT-10). No contiene lógica de negocio ni SQL.
 */
public class LoginController {

    @FXML
    private TextField txtUsuario;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private Label lblMensaje;

    @FXML
    private void onIniciarSesion() {
        if (txtUsuario.getText().isBlank() || txtPassword.getText().isBlank()) {
            lblMensaje.setText("Ingrese usuario y contraseña.");
            return;
        }
        // TODO OPT-10: invocar AuthService.autenticar(usuario, password)
        lblMensaje.setText("Autenticación pendiente de implementar (OPT-10).");
    }
}
