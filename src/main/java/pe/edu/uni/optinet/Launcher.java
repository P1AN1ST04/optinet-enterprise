package pe.edu.uni.optinet;

/**
 * Clase lanzadora para el .jar ejecutable.
 * JavaFX exige que la clase main del jar no extienda Application.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
