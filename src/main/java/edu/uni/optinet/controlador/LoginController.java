package edu.uni.optinet.controlador;

import edu.uni.optinet.MainApp;
import edu.uni.optinet.datos.impl.UsuarioDAOImpl;
import edu.uni.optinet.servicio.AuthService;
import edu.uni.optinet.servicio.ResultadoLogin;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controlador de Login.fxml (Guías 04 y 05).
 * Solo traduce los eventos de la vista: la autenticación la decide AuthService.
 */
public class LoginController {

    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblMensaje;

    private final AuthService authService = new AuthService(new UsuarioDAOImpl());

    @FXML
    private void onIngresar() {
        try {
            ResultadoLogin resultado = authService.autenticar(txtUsuario.getText(), txtPassword.getText());
            if (resultado.esExitoso()) {
                Navegacion.cambiarEscena(txtUsuario, "Principal.fxml", MainApp.TITULO, 1280, 760, true);
            } else {
                lblMensaje.setText(resultado.mensaje());
                txtPassword.clear();
                txtPassword.requestFocus();
            }
        } catch (Exception ex) {
            lblMensaje.setText("No se pudo conectar a la base de datos.");
            ex.printStackTrace(); // el detalle va a la consola, no a la pantalla
        }
    }
}
