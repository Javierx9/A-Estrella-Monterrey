package es.upm.ia.metrorrey.interfaz;

import es.upm.ia.metrorrey.Formato;
import es.upm.ia.metrorrey.busqueda.CosteArista;
import es.upm.ia.metrorrey.busqueda.Itinerario;
import es.upm.ia.metrorrey.busqueda.NodoBusqueda;
import es.upm.ia.metrorrey.busqueda.PasoItinerario;
import es.upm.ia.metrorrey.busqueda.PasoTransbordo;
import es.upm.ia.metrorrey.busqueda.PasoTraza;
import es.upm.ia.metrorrey.busqueda.PasoViaje;
import es.upm.ia.metrorrey.busqueda.ResultadoBusqueda;
import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Red;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.util.List;

/*
 * Panel de la derecha con el resultado de A*. Arriba un resumen y debajo tres pestañas:
 *   - Itinerario: los pasos del viaje
 *   - Coste: de qué se compone g y el valor de h en el origen
 *   - Traza A*: una fila por cada nodo que se saca de ABIERTA
 */
final class PanelResultado extends VBox {

    private final Label resumen = new Label();
    private final VBox itinerario = new VBox(6);
    private final VBox coste = new VBox(8);
    private final VBox traza = new VBox(8);
    private AccionesUsuario acciones; // para los botones de estación alternativa

    PanelResultado() {
        super(10);
        setPadding(new Insets(10));
        setPrefWidth(470);
        resumen.getStyleClass().add("titulo");
        resumen.setWrapText(true);

        TabPane pestanas = new TabPane();
        pestanas.getTabs().add(new Tab("Itinerario", conScroll(itinerario)));
        pestanas.getTabs().add(new Tab("Coste g y h", conScroll(coste)));
        pestanas.getTabs().add(new Tab("Traza A*", conScroll(traza)));
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(pestanas, Priority.ALWAYS);
        getChildren().addAll(resumen, pestanas);
    }

    void setAcciones(AccionesUsuario acciones) {
        this.acciones = acciones;
    }

    private static ScrollPane conScroll(VBox contenido) {
        contenido.setPadding(new Insets(10));
        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        return scroll;
    }

    // Cuando todavía no hay ruta que enseñar
    void mostrarMensaje(String mensaje) {
        resumen.setText(mensaje);
        itinerario.getChildren().clear();
        coste.getChildren().clear();
        traza.getChildren().clear();
    }

    // Lo llama la ventana después de ejecutar A*. Si no hay ruta, it es null
    void mostrar(ResultadoBusqueda r, Itinerario it, Red red) {
        mostrarMensaje("");
        if (r.hayRuta()) {
            resumen.setText(r.getOrigen().getNombre() + " → " + r.getDestino().getNombre() + ": "
                    + Formato.duracion(it.getTiempoRealSegundos()) + "\n"
                    + plural(it.getTransbordos(), "transbordo") + ", " + plural(it.getParadas(), "parada"));
            mostrarItinerario(r, it);
            mostrarCoste(r, red);
        } else {
            mostrarSinRuta(r);
        }
        mostrarTraza(r); // la traza se enseña siempre, también si no hay ruta
    }

    private void mostrarSinRuta(ResultadoBusqueda r) {
        resumen.setText("No hay ruta");
        itinerario.getChildren().add(texto(r.getMensaje()));
        // si el origen o el destino no se pueden usar, se propone la estación más cercana
        if (r.getSugerenciaOrigen() != null) {
            itinerario.getChildren().add(botonSugerencia("Salir desde " + r.getSugerenciaOrigen().getNombre(),
                    r.getSugerenciaOrigen(), true));
        }
        if (r.getSugerenciaDestino() != null) {
            itinerario.getChildren().add(botonSugerencia("Llegar a " + r.getSugerenciaDestino().getNombre(),
                    r.getSugerenciaDestino(), false));
        }
    }

    private Button botonSugerencia(String texto, Estacion estacion, boolean comoOrigen) {
        Button boton = new Button(texto);
        boton.setOnAction(new UsarSugerencia(estacion, comoOrigen));
        return boton;
    }

    // ====================== ITINERARIO ======================

    private void mostrarItinerario(ResultadoBusqueda r, Itinerario it) {
        itinerario.getChildren().add(texto("Salida: " + r.getOrigen().getNombre()));
        for (PasoItinerario paso : it.getPasos()) {
            Label linea;
            if (paso.esTransbordo()) {
                PasoTransbordo t = (PasoTransbordo) paso;
                linea = texto("Transbordo en " + t.getEstacion().getNombre() + ": " + t.getDeLinea() + " → "
                        + t.getALinea() + " (" + Formato.duracion(t.getSegundos()) + ")");
            } else {
                PasoViaje v = (PasoViaje) paso;
                linea = texto(v.getLinea() + ": " + v.getDesde().getNombre() + " → " + v.getHasta().getNombre()
                        + "\n   dirección " + v.getDireccion().getNombre() + ", " + plural(v.getParadas(), "parada") + ", "
                        + Formato.duracion(v.getSegundos()));
                linea.setGraphic(new Circle(6, Color.web(v.getLinea().getColor())));
            }
            itinerario.getChildren().add(linea);
            for (String aviso : paso.getAvisos()) {
                Label l = texto("   " + aviso);
                l.getStyleClass().add("aviso");
                itinerario.getChildren().add(l);
            }
        }
        itinerario.getChildren().add(texto("Llegada: " + r.getDestino().getNombre()));
        if (it.getPenalizacionSegundos() > 0) {
            Label nota = texto("La penalización por transbordo suma " + Formato.duracion(it.getPenalizacionSegundos())
                    + " a g, pero no es tiempo real.");
            nota.getStyleClass().add("texto-suave");
            itinerario.getChildren().add(nota);
        }
    }

    // ====================== COSTE ======================

    private void mostrarCoste(ResultadoBusqueda r, Red red) {
        // Desglose de g(meta)
        String[][] desglose = {
            {"Tiempo en tren", Formato.segundos(r.getTiempoBaseTramos())},
            {"Tiempo de transbordos", Formato.segundos(r.getTiempoBaseTransbordos())},
            {"Extra por clima", Formato.segundos(r.getExtraClima())},
            {"Extra por incidencias", Formato.segundos(r.getExtraIncidencias())},
            {"Penalización por transbordos", Formato.segundos(r.getPenalizacionPreferencia())},
            {"g(meta)", Formato.segundos(r.getCoste())}
        };
        coste.getChildren().add(tabla(new String[] {"Concepto", "Segundos"}, desglose, -1));

        // Heurística: h(origen) tiene que ser menor o igual que el coste real (admisible)
        coste.getChildren().add(texto("Heurística: " + r.getHeuristica()
                + "\nv_max = " + Formato.velocidad(red.getVelocidadMaximaMs())
                + "\nh(origen) = " + Formato.decimal(r.getHOrigen(), 1) + " s  ≤  g(meta) = "
                + Formato.decimal(r.getCoste(), 1) + " s"));

        // Coste de cada arista del camino y g acumulada
        List<NodoBusqueda> pasos = r.getPasos();
        String[][] filas = new String[pasos.size()][];
        for (int i = 0; i < pasos.size(); i++) {
            NodoBusqueda n = pasos.get(i);
            CosteArista c = n.getCoste();
            filas[i] = new String[] {nombreArista(n.getArista()), Formato.decimal(c.getTotal(), 0),
                Formato.decimal(n.getG(), 0)};
        }
        coste.getChildren().add(tabla(new String[] {"Arista", "c(n,m)", "g"}, filas, -1));
    }

    private static String nombreArista(Arista a) {
        String texto;
        if (a.esTransbordo()) {
            texto = "Transbordo " + a.getOrigen().getLinea() + "→" + a.getDestino().getLinea() + " en "
                    + a.getOrigen().getEstacion().getNombre();
        } else {
            texto = a.getOrigen().getEstacion().getNombre() + " → " + a.getDestino().getEstacion().getNombre();
        }
        return texto;
    }

    // ====================== TRAZA ======================

    private void mostrarTraza(ResultadoBusqueda r) {
        traza.getChildren().add(texto(r.getNodosExpandidos() + " nodos expandidos, " + r.getNodosGenerados()
                + " generados"));
        List<PasoTraza> pasos = r.getTraza();
        String[][] filas = new String[pasos.size()][];
        int filaMeta = -1;
        for (int i = 0; i < pasos.size(); i++) {
            PasoTraza p = pasos.get(i);
            filas[i] = new String[] {String.valueOf(p.getIteracion()), p.getEstado().toString(),
                Formato.decimal(p.getG(), 0), Formato.decimal(p.getH(), 0), Formato.decimal(p.getF(), 0),
                String.valueOf(p.getTamanoAbierta()), String.valueOf(p.getTamanoCerrada())};
            if (p.esMeta()) {
                filaMeta = i;
            }
        }
        traza.getChildren().add(tabla(new String[] {"#", "Nodo", "g", "h", "f", "Abierta", "Cerrada"}, filas,
                filaMeta));
    }

    // ====================== AYUDANTES ======================

    // Tabla sencilla con un GridPane: la fila 0 son los títulos. filaResaltada se pinta en verde (-1 = ninguna)
    private static GridPane tabla(String[] titulos, String[][] filas, int filaResaltada) {
        GridPane rejilla = new GridPane();
        for (int c = 0; c < titulos.length; c++) {
            Label l = new Label(titulos[c]);
            l.getStyleClass().add("tabla-cabecera");
            l.setMaxWidth(Double.MAX_VALUE);
            l.setMinWidth(Region.USE_PREF_SIZE); // que no se corte el texto con "..."
            rejilla.add(l, c, 0);
        }
        for (int f = 0; f < filas.length; f++) {
            for (int c = 0; c < filas[f].length; c++) {
                Label l = new Label(filas[f][c]);
                l.getStyleClass().add("tabla-celda");
                l.setMaxWidth(Double.MAX_VALUE);
                l.setMinWidth(Region.USE_PREF_SIZE);
                if (f == filaResaltada) {
                    l.getStyleClass().add("tabla-meta");
                }
                rejilla.add(l, c, f + 1);
            }
        }
        return rejilla;
    }

    // "1 parada", "3 paradas"
    private static String plural(int n, String palabra) {
        String texto = n + " " + palabra;
        if (n != 1) {
            texto = texto + "s";
        }
        return texto;
    }

    private static Label texto(String s) {
        Label l = new Label(s);
        l.setWrapText(true);
        return l;
    }

    private final class UsarSugerencia implements EventHandler<ActionEvent> {
        private final Estacion estacion;
        private final boolean comoOrigen;

        UsarSugerencia(Estacion estacion, boolean comoOrigen) {
            this.estacion = estacion;
            this.comoOrigen = comoOrigen;
        }

        @Override
        public void handle(ActionEvent evento) {
            if (comoOrigen) {
                acciones.elegirOrigen(estacion);
            } else {
                acciones.elegirDestino(estacion);
            }
        }
    }
}
