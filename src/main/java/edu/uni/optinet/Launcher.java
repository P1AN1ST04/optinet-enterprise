package edu.uni.optinet;

/**
 * Clase que se ejecuta desde IntelliJ (Run) y desde el .jar.
 * JavaFX exige que la clase main no extienda Application cuando el
 * proyecto no usa module-info; por eso esta clase solo llama a MainApp.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
