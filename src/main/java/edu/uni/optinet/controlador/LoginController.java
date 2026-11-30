package edu.uni.optinet.controlador;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controlador de Login.fxml (Guías 04 y 05).
 * Solo traduce los eventos de la vista: valida campos vacíos y delega la
 * autenticación a la capa de servicio. Nunca escribe SQL.
 */
public class LoginController {

    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblMensaje;

    @FXML
    private void onIngresar() {
        String usuario = txtUsuario.getText();
        String clave = txtPassword.getText();
        if (usuario.isBlank() || clave.isBlank()) {
            lblMensaje.setText("Ingrese usuario y contraseña.");
            return;
        }
        // OPT-10: AuthService.autenticar(usuario, clave) con BCrypt, bloqueo al 3er
        // intento y registro en LogAcceso. Si es válido, navegar a Principal.fxml.
        // Ante SQLException: mensaje genérico en pantalla y ex.printStackTrace().
        lblMensaje.setText("Autenticación pendiente (OPT-10).");
    }
}
