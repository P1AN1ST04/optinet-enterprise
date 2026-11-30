package edu.uni.optinet.controlador;

import java.io.IOException;
import java.net.URL;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * Utilidades de navegación entre vistas FXML (Guía 04: se reemplaza la
 * escena del mismo Stage en lugar de abrir otra ventana).
 */
final class Navegacion {

    static final String RUTA_VISTAS = "/edu/uni/optinet/vista/";
    static final String CSS = "/edu/uni/optinet/css/estilos.css";

    private Navegacion() {
    }

    static URL recurso(String vista) {
        return Navegacion.class.getResource(RUTA_VISTAS + vista);
    }

    static Parent cargar(String vista) throws IOException {
        URL url = recurso(vista);
        if (url == null) {
            throw new IOException("No existe la vista " + vista);
        }
        return FXMLLoader.load(url);
    }

    /** Reemplaza la escena de la ventana que contiene al nodo dado. */
    static void cambiarEscena(Node origen, String vista, String titulo, double ancho, double alto,
                              boolean redimensionable) throws IOException {
        Stage stage = (Stage) origen.getScene().getWindow();
        Scene escena = new Scene(cargar(vista), ancho, alto);
        escena.getStylesheets().add(Navegacion.class.getResource(CSS).toExternalForm());
        stage.setScene(escena);
        stage.setTitle(titulo);
        stage.setResizable(redimensionable);
        stage.centerOnScreen();
    }

    /** Mensaje genérico para el usuario; el detalle técnico va a la consola (semana 12). */
    static void mostrarError(String mensaje, Exception e) {
        new Alert(Alert.AlertType.ERROR, mensaje).showAndWait();
        if (e != null) {
            e.printStackTrace();
        }
    }
}
