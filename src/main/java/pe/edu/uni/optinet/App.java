package pe.edu.uni.optinet;

import java.io.IOException;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Punto de entrada JavaFX de OptiNet Enterprise.
 * Carga la vista inicial (Login) desde FXML.
 */
public class App extends Application {

    public static final String TITULO = "OptiNet Enterprise v1.0";

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("vista/LoginView.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(App.class.getResource("css/estilos.css").toExternalForm());
        stage.setTitle(TITULO);
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    @Override
    public void stop() {
        pe.edu.uni.optinet.util.ConexionBD.cerrar();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
