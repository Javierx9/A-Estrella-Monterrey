package es.upm.ia.metrorrey.interfaz;

import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Linea;
import es.upm.ia.metrorrey.modelo.Red;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Callback;

/*
 * Cómo se ve cada estación dentro de los desplegables (ComboBox)
 * En vez de mostrar solo el nombre, pintamos un circulito por cada línea que pasa
 * por la estación por ejemplo Cuauhtémoc lleva el de la L1 y el de la L2
 */
final class CeldaEstacion extends ListCell<Estacion> {

    private final Red red;
    private final String textoVacio; // lo que se ve si aún no hay estación elegida (puede ser null)

    CeldaEstacion(Red red, String textoVacio) {
        this.red = red;
        this.textoVacio = textoVacio;
        setText(textoVacio);
    }

    // JavaFX llama a este metodo cada vez que la celda tiene que mostrar otra estación
    @Override // para indicar que sobreescribe
    protected void updateItem(Estacion estacion, boolean vacia) {
        super.updateItem(estacion, vacia);
        if (vacia || estacion == null) {
            setText(textoVacio);
            setGraphic(null);
        } else {
            // Un círculo del color de cada línea de la estación
            HBox puntos = new HBox(3);
            for (Linea l : red.getLineas(estacion)) {
                puntos.getChildren().add(new Circle(4.5, Color.web(l.getColor())));
            }
            setGraphic(puntos);
            setGraphicTextGap(8); // separación entre los círculos y el nombre
            setText(estacion.getNombre());
        }
    }

    /*
     * El ComboBox necesita un objeto que le cree celdas nuevas cuando las necesita
     * Lo hacemos con una clase en vez de con una lambda porque en el grupo no usamos lambdas
     */
    static final class Fabrica implements Callback<ListView<Estacion>, ListCell<Estacion>> {

        private final Red red;

        Fabrica(Red red) {
            this.red = red;
        }

        @Override // idnicar que se sobreescribe
        public ListCell<Estacion> call(ListView<Estacion> lista) {
            return new CeldaEstacion(red, null);
        }
    }
}