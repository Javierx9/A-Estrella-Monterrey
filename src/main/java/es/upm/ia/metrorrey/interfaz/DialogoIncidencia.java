package es.upm.ia.metrorrey.interfaz;

import es.upm.ia.metrorrey.incidencias.Incidencia;
import es.upm.ia.metrorrey.incidencias.TipoIncidencia;
import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Red;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.util.Callback;
import javafx.util.StringConverter;

import java.util.List;

/*
 * Ventana emergente para añadir una incidencia nueva
 * Dialog<Incidencia> significa que, al cerrarse, el diálogo devuelve una Incidencia o null si el usuario cancela
 * Implementa EventHandler para enterarse de cuándo cambia algún desplegable
 */
final class DialogoIncidencia extends Dialog<Incidencia> implements EventHandler<ActionEvent> {

    // Campos del formulario
    private final ComboBox<TipoIncidencia> tipo;
    private final ComboBox<Estacion> estacion;
    private final ComboBox<Arista> tramo;
    private final Spinner<Integer> minutos = new Spinner<Integer>(1, 120, 5); // mín 1, máx 120, empieza en 5
    private final TextField descripcion = new TextField();

    // Las etiquetas las guardamos como atributos para poder ocultarlas junto con su campo
    private final Label etiquetaEstacion = new Label("Estación");
    private final Label etiquetaTramo = new Label("Tramo");
    private final Label etiquetaMinutos = new Label("Minutos extra");

    private final ButtonType tipoAnadir = new ButtonType("Añadir", ButtonBar.ButtonData.OK_DONE);

    // estacionInicial viene rellena si se abre desde el mapa (clic en una estación); si no, es null
    DialogoIncidencia(Red red, ObservableList<Estacion> estacionesOrdenadas, Estacion estacionInicial, String hojaEstilos) {
        setTitle("Nueva incidencia");
        setHeaderText(null);
        getDialogPane().getStylesheets().add(hojaEstilos);
        getDialogPane().getButtonTypes().add(tipoAnadir);
        getDialogPane().getButtonTypes().add(ButtonType.CANCEL);

        // Desplegable con todos los tipos de incidencia
        tipo = new ComboBox<TipoIncidencia>(FXCollections.observableArrayList(TipoIncidencia.values()));
        tipo.setMaxWidth(Double.MAX_VALUE);

        // Desplegable de estaciones, con los puntitos de color de CeldaEstacion
        estacion = new ComboBox<Estacion>(estacionesOrdenadas);
        estacion.setCellFactory(new CeldaEstacion.Fabrica(red));
        estacion.setButtonCell(new CeldaEstacion(red, "Elige una estación"));
        estacion.setMaxWidth(Double.MAX_VALUE);

        // Desplegable de tramos; el conversor decide cómo se escribe cada tramo
        tramo = new ComboBox<Arista>(FXCollections.observableArrayList(red.getTramos()));
        tramo.setConverter(new ConversorTramo());
        tramo.setPromptText("Elige un tramo");
        tramo.setMaxWidth(Double.MAX_VALUE);

        descripcion.setPromptText("Opcional");

        // Rejilla de 2 columnas: etiquetas a la izquierda y campos a la derecha
        GridPane rejilla = new GridPane();
        rejilla.setHgap(10);
        rejilla.setVgap(8);
        rejilla.addRow(0, new Label("Tipo"), tipo);
        rejilla.addRow(1, etiquetaEstacion, estacion);
        rejilla.addRow(2, etiquetaTramo, tramo);
        rejilla.addRow(3, etiquetaMinutos, minutos);
        rejilla.addRow(4, new Label("Descripción"), descripcion);
        rejilla.setPrefWidth(450);
        getDialogPane().setContent(rejilla);

        // Si venimos del mapa, dejamos la estación ya elegida y proponemos "estación cerrada"
        if (estacionInicial != null) {
            estacion.setValue(estacionInicial);
            tramo.setValue(primerTramoDe(estacionInicial, red.getTramos()));
            tipo.setValue(TipoIncidencia.ESTACION_CERRADA);
        } else {
            tipo.setValue(TipoIncidencia.RETRASO_TRAMO);
        }

        // Cuando cambie cualquiera de estos desplegables se llama a handle()
        tipo.setOnAction(this);
        estacion.setOnAction(this);
        tramo.setOnAction(this);
        setResultConverter(new ConversorResultado());
        actualizar();
    }

    @Override //para indicar que se sobreescribe
    public void handle(ActionEvent evento) {
        actualizar();
    }

    // Enseña solo los campos que necesita el tipo elegido y activa "Añadir" si está todoo rellenado
    private void actualizar() {
        TipoIncidencia t = tipo.getValue();
        boolean deTramo = t.esDeTramo();
        // Las incidencias de tramo piden un tramo; las de estación, una estación
        mostrar(etiquetaEstacion, !deTramo);
        mostrar(estacion, !deTramo);
        mostrar(etiquetaTramo, deTramo);
        mostrar(tramo, deTramo);
        // Solo los retrasos y la escalera averiada añaden minutos
        mostrar(etiquetaMinutos, t.usaSegundos());
        mostrar(minutos, t.usaSegundos());

        Node botonAnadir = getDialogPane().lookupButton(tipoAnadir);
        botonAnadir.setDisable(!esValido());

        // Al mostrar u ocultar campos cambia el tamaño, así que reajustamos la ventana la comprobación es porque la
        // primera vez la ventana todavía no existe
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().sizeToScene();
        }
    }

    // setManaged(false) hace que el campo oculto tampoco ocupe hueco en la rejilla
    private static void mostrar(Node nodo, boolean visible) {
        nodo.setVisible(visible);
        nodo.setManaged(visible);
    }

    // Válido si está elegido el tramo o la estación según el tipo
    private boolean esValido() {
        boolean valido;
        if (tipo.getValue().esDeTramo()) {
            valido = tramo.getValue() != null;
        } else {
            valido = estacion.getValue() != null;
        }
        return valido;
    }

    // Busca el primer tramo que toca la estación, para dejarlo preseleccionado null si no hay
    private static Arista primerTramoDe(Estacion e, List<Arista> tramos) {
        Arista encontrado = null;
        int i = 0;
        while (i < tramos.size() && encontrado == null) {
            Arista a = tramos.get(i);
            if (a.getOrigen().getEstacion().equals(e) || a.getDestino().getEstacion().equals(e)) {
                encontrado = a;
            }
            i++;
        }
        return encontrado;
    }

    // Crea la incidencia con lo que ha rellenado el usuario los minutos se pasan a segundos
    private Incidencia crear() {
        TipoIncidencia t = tipo.getValue();
        int segundos = 0;
        if (t.usaSegundos()) {
            segundos = minutos.getValue() * 60;
        }
        Incidencia incidencia;
        if (t.esDeTramo()) {
            incidencia = Incidencia.enTramo(t, tramo.getValue(), segundos, descripcion.getText());
        } else {
            incidencia = Incidencia.enEstacion(t, estacion.getValue(), segundos, descripcion.getText());
        }
        return incidencia;
    }

    // Cómo se escribe cada tramo en el desplegable, por ejemplo "L1 · Talleres – San Bernabé"
    private static final class ConversorTramo extends StringConverter<Arista> {

        @Override //sobreescribe
        public String toString(Arista a) {
            String texto = "";
            if (a != null) {
                texto = a.getOrigen().getLinea() + " · " + a.getOrigen().getEstacion().getNombre()
                        + " – " + a.getDestino().getEstacion().getNombre();
            }
            return texto;
        }

        // Obligatorio por StringConverter, pero no se usa porque no se puede escribir en el desplegable
        @Override // sobreescribe
        public Arista fromString(String texto) {
            return null;
        }
    }

    // Al cerrar el diálogo con "Añadir" devuelve la incidencia; con "Cancelar", null
    private final class ConversorResultado implements Callback<ButtonType, Incidencia> {

        @Override // sobreescribe
        public Incidencia call(ButtonType boton) {
            Incidencia resultado = null;
            if (boton == tipoAnadir) {
                resultado = crear();
            }
            return resultado;
        }
    }
}