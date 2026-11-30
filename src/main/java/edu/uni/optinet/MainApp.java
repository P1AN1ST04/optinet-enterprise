package edu.uni.optinet;

import edu.uni.optinet.datos.ConexionBD;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Clase de arranque de OptiNet Enterprise (Guía 04).
 * Muestra la ventana de Login.
 */
public class MainApp extends Application {

    public static final String TITULO = "OptiNet Enterprise v1.0";

    @Override
    public void start(Stage stage) throws Exception {
        Parent raiz = FXMLLoader.load(getClass().getResource("/edu/uni/optinet/vista/Login.fxml"));
        Scene escena = new Scene(raiz, 420, 360);
        escena.getStylesheets().add(getClass().getResource("/edu/uni/optinet/css/estilos.css").toExternalForm());
        stage.setScene(escena);
        stage.setTitle("Iniciar sesión - " + TITULO);
        stage.setResizable(false);
        stage.show();
    }

    @Override
    public void stop() {
        ConexionBD.cerrar();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
