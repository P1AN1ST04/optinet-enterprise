package edu.uni.optinet.controlador;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.ResourceBundle;

import edu.uni.optinet.MainApp;
import edu.uni.optinet.modelo.Modulo;
import edu.uni.optinet.modelo.Usuario;
import edu.uni.optinet.servicio.Sesion;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

/**
 * Controlador de Principal.fxml: barra superior con el usuario y menú lateral
 * que muestra solo los módulos permitidos para su rol (RBAC, OPT-11).
 */
public class PrincipalController implements Initializable {

    @FXML private BorderPane raiz;
    @FXML private VBox menuLateral;
    @FXML private Label lblUsuario;
    @FXML private Label lblRol;

    private final Map<Modulo, Button> botones = new EnumMap<>(Modulo.class);

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        Usuario usuario = Sesion.usuarioRequerido();
        lblUsuario.setText(usuario.getNombreCompleto());
        lblRol.setText(usuario.getRol().getNombre());

        for (Modulo modulo : Modulo.values()) {
            if (Sesion.puedeAcceder(modulo)) {
                Button boton = new Button(modulo.getTitulo());
                boton.getStyleClass().add("menu-boton");
                boton.setMaxWidth(Double.MAX_VALUE);
                boton.setOnAction(e -> abrirModulo(modulo));
                botones.put(modulo, boton);
                menuLateral.getChildren().add(boton);
            }
        }
        mostrarInicio(usuario);
    }

    private void abrirModulo(Modulo modulo) {
        botones.values().forEach(b -> b.getStyleClass().remove("menu-activo"));
        botones.get(modulo).getStyleClass().add("menu-activo");
        if (Navegacion.recurso(modulo.getVista()) == null) {
            mostrarMensajeCentro(modulo.getTitulo(), "Módulo en construcción.");
            return;
        }
        try {
            raiz.setCenter(Navegacion.cargar(modulo.getVista()));
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo abrir el módulo " + modulo.getTitulo() + ".", e);
        }
    }

    private void mostrarInicio(Usuario usuario) {
        mostrarMensajeCentro("Bienvenido, " + usuario.getNombreCompleto(),
                "Seleccione un módulo en el menú de la izquierda.");
    }

    private void mostrarMensajeCentro(String titulo, String detalle) {
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("titulo");
        Label lblDetalle = new Label(detalle);
        lblDetalle.getStyleClass().add("subtitulo");
        VBox caja = new VBox(8, lblTitulo, lblDetalle);
        caja.setAlignment(Pos.CENTER);
        raiz.setCenter(caja);
    }

    @FXML
    private void onCerrarSesion() {
        Sesion.cerrar();
        try {
            Navegacion.cambiarEscena(raiz, "Login.fxml", "Iniciar sesión - " + MainApp.TITULO, 420, 360, false);
        } catch (Exception e) {
            Navegacion.mostrarError("No se pudo volver a la pantalla de inicio de sesión.", e);
        }
    }
}
