package es.upm.ia.metrorrey;

import es.upm.ia.metrorrey.clima.ServicioClima;
import es.upm.ia.metrorrey.datos.CargadorRed;
import es.upm.ia.metrorrey.interfaz.VentanaPrincipal;
import es.upm.ia.metrorrey.modelo.Red;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;

/** Punto de entrada de la aplicación JavaFX. */
public final class App extends Application {

    /** Fichero donde se guardan las incidencias (en la carpeta desde la que se ejecuta). */
    private static final Path FICHERO_INCIDENCIAS = Path.of("incidencias.csv");

    @Override
    public void start(Stage escenario) {
        Red red;
        try {
            red = CargadorRed.cargarDesdeRecursos();
        } catch (IOException e) {
            Alert alerta = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alerta.setHeaderText("No se pudieron cargar los datos de la red");
            alerta.showAndWait();
            Platform.exit();
            return;
        }

        VentanaPrincipal ventana = new VentanaPrincipal(red, FICHERO_INCIDENCIAS, new ServicioClima());
        Rectangle2D pantalla = Screen.getPrimary().getVisualBounds();
        double ancho = Math.min(1440, pantalla.getWidth() * 0.95);
        double alto = Math.min(900, pantalla.getHeight() * 0.92);

        escenario.setTitle("Metrorrey · Ruta óptima con A*");
        escenario.setScene(new Scene(ventana.raiz(), ancho, alto));
        escenario.setMinWidth(Math.min(1100, pantalla.getWidth()));
        escenario.setMinHeight(Math.min(680, pantalla.getHeight()));
        escenario.show();
        ventana.iniciar();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
