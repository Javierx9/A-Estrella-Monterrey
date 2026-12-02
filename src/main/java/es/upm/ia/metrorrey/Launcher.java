package es.upm.ia.metrorrey;

/*
 * Lanzador para ejecutar desde el IDE con el botón "Run".
 *
 * <p>Si se ejecuta directamente {@link App} sin JavaFX en el module-path, Java muestra
 * "JavaFX runtime components are missing". Ejecutar esta clase (que no hereda de
 * Application) evita ese error cuando JavaFX está en el classpath, como ocurre al
 * importar el proyecto Maven en IntelliJ o Eclipse.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
