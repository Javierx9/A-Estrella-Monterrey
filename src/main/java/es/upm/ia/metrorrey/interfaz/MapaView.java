package es.upm.ia.metrorrey.interfaz;

import es.upm.ia.metrorrey.busqueda.NodoBusqueda;
import es.upm.ia.metrorrey.busqueda.ResultadoBusqueda;
import es.upm.ia.metrorrey.incidencias.Incidencia;
import es.upm.ia.metrorrey.incidencias.TipoIncidencia;
import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Linea;
import es.upm.ia.metrorrey.modelo.Red;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/*
 * Mapa del metro dibujado con la latitud y longitud de cada estación.
 * Rueda del ratón: zoom. Arrastrar: mover el mapa. Clic en una estación: menú para elegirla.
 * Cada vez que cambia algo se borra todo y se vuelve a dibujar (con 38 estaciones va de sobra).
 */
public final class MapaView extends Pane {

    static final Color COLOR_INCIDENCIA = Color.web("#E8871E");
    static final Color COLOR_CORTE = Color.web("#C62839");
    private static final Color COLOR_EXPLORADA = Color.web("#1565C0", 0.2);
    private static final double MARGEN = 50;

    private final Red red;
    private final Group dibujo = new Group();
    private final Map<Estacion, Point2D> posiciones = new HashMap<Estacion, Point2D>();
    private double latMin;
    private double latMax;
    private double lonMin;
    private double lonMax;

    // Lo que hay que dibujar
    private Estacion origen;
    private Estacion destino;
    private ResultadoBusqueda resultado;
    private List<Incidencia> incidencias;
    private boolean verExplorados = true;
    private AccionesUsuario acciones;

    // Zoom y arrastre
    private double zoom = 1;
    private double moverX = 0;
    private double moverY = 0;
    private double ratonX;
    private double ratonY;

    public MapaView(Red red) {
        this.red = red;
        getStyleClass().add("mapa");
        getChildren().add(dibujo);
        calcularLimites();

        // recorte para que al hacer zoom no se salga nada del recuadro
        Rectangle recorte = new Rectangle();
        recorte.widthProperty().bind(widthProperty());
        recorte.heightProperty().bind(heightProperty());
        setClip(recorte);

        AlCambiarTamano redibujar = new AlCambiarTamano();
        widthProperty().addListener(redibujar);
        heightProperty().addListener(redibujar);
        setOnScroll(new Rueda());
        Arrastre arrastre = new Arrastre();
        setOnMousePressed(arrastre);
        setOnMouseDragged(arrastre);
    }

    void setAcciones(AccionesUsuario acciones) {
        this.acciones = acciones;
    }

    // La ventana lo llama cada vez que hay una ruta nueva (resultado puede ser null)
    void actualizar(Estacion origen, Estacion destino, ResultadoBusqueda resultado, List<Incidencia> incidencias) {
        this.origen = origen;
        this.destino = destino;
        this.resultado = resultado;
        this.incidencias = incidencias;
        dibujar();
    }

    void restablecerVista() {
        zoom = 1;
        moverX = 0;
        moverY = 0;
        dibujar();
    }

    private void calcularLimites() {
        latMin = 90;
        latMax = -90;
        lonMin = 180;
        lonMax = -180;
        for (Estacion e : red.getEstaciones()) {
            latMin = Math.min(latMin, e.getLatitud());
            latMax = Math.max(latMax, e.getLatitud());
            lonMin = Math.min(lonMin, e.getLongitud());
            lonMax = Math.max(lonMax, e.getLongitud());
        }
    }

    // Pasa latitud y longitud a píxeles para que la red quepa centrada en el panel
    private void calcularPosiciones() {
        // un grado de longitud mide menos que uno de latitud: se corrige con el coseno de la latitud
        double cos = Math.cos(Math.toRadians((latMin + latMax) / 2));
        double anchoGeo = (lonMax - lonMin) * cos;
        double altoGeo = latMax - latMin;
        double escala = Math.min((getWidth() - 2 * MARGEN) / anchoGeo, (getHeight() - 2 * MARGEN) / altoGeo);
        double x0 = (getWidth() - anchoGeo * escala) / 2;
        double y0 = (getHeight() - altoGeo * escala) / 2;
        for (Estacion e : red.getEstaciones()) {
            double x = x0 + (e.getLongitud() - lonMin) * cos * escala;
            double y = y0 + (latMax - e.getLatitud()) * escala; // en pantalla la y crece hacia abajo
            posiciones.put(e, new Point2D(x * zoom + moverX, y * zoom + moverY));
        }
    }

    // ====================== DIBUJO ======================

    private void dibujar() {
        if (getWidth() > 0 && getHeight() > 0 && incidencias != null) {
            calcularPosiciones();
            dibujo.getChildren().clear();

            // Estaciones y tramos que forman parte de la ruta
            Set<Estacion> enRuta = new HashSet<Estacion>();
            Set<Arista> tramosRuta = new HashSet<Arista>();
            if (resultado != null && resultado.hayRuta()) {
                for (NodoBusqueda n : resultado.getCamino()) {
                    enRuta.add(n.getEstado().getEstacion());
                }
                for (NodoBusqueda n : resultado.getPasos()) {
                    tramosRuta.add(n.getArista());
                }
            }
            boolean hayRuta = !enRuta.isEmpty();

            // 1. Estaciones exploradas por A* (las que han pasado a CERRADA)
            if (verExplorados && resultado != null) {
                for (Estacion e : resultado.getEstacionesExploradas()) {
                    Point2D p = posiciones.get(e);
                    dibujo.getChildren().add(new Circle(p.getX(), p.getY(), 14, COLOR_EXPLORADA));
                }
            }

            // 2. Tramos. Si hay ruta, los que no son de la ruta se ven más claros
            for (Arista t : red.getTramos()) {
                Point2D a = posiciones.get(t.getOrigen().getEstacion());
                Point2D b = posiciones.get(t.getDestino().getEstacion());
                Line linea = new Line(a.getX(), a.getY(), b.getX(), b.getY());
                linea.setStroke(Color.web(t.getOrigen().getLinea().getColor()));
                linea.setStrokeWidth(6);
                linea.setStrokeLineCap(StrokeLineCap.ROUND);
                if (esDeLaRuta(t, tramosRuta)) {
                    linea.setStrokeWidth(9);
                } else if (hayRuta) {
                    linea.setOpacity(0.3);
                }
                if (estaCortado(t)) {
                    linea.getStrokeDashArray().addAll(6.0, 8.0); // tramo cortado: línea discontinua
                }
                dibujo.getChildren().add(linea);
            }

            // 3. Estaciones con su nombre
            for (Estacion e : red.getEstaciones()) {
                boolean apagada = hayRuta && !enRuta.contains(e);
                dibujo.getChildren().add(circuloEstacion(e, apagada));
                dibujo.getChildren().add(nombre(e, enRuta.contains(e), apagada));
            }

            // 4. Incidencias
            for (Incidencia i : incidencias) {
                dibujo.getChildren().add(marcaIncidencia(i));
            }

            // 5. Origen (A) y destino (B)
            if (origen != null) {
                dibujo.getChildren().add(marca(origen, "A", Color.web("#1B8A5A")));
            }
            if (destino != null) {
                dibujo.getChildren().add(marca(destino, "B", Color.web("#C62839")));
            }
        }
    }

    // Un tramo es de la ruta si la ruta pasa por él en un sentido o en el otro
    private static boolean esDeLaRuta(Arista t, Set<Arista> tramosRuta) {
        boolean es = false;
        for (Arista a : tramosRuta) {
            if (a.getOrigen().getLinea() == t.getOrigen().getLinea()
                    && ((a.getOrigen().equals(t.getOrigen()) && a.getDestino().equals(t.getDestino()))
                    || (a.getOrigen().equals(t.getDestino()) && a.getDestino().equals(t.getOrigen())))) {
                es = true;
            }
        }
        return es;
    }

    private boolean estaCortado(Arista t) {
        boolean cortado = false;
        for (Incidencia i : incidencias) {
            if (i.getTipo() == TipoIncidencia.TRAMO_CORTADO && i.afectaTramo(t)) {
                cortado = true;
            }
        }
        return cortado;
    }

    // Círculo blanco con borde del color de la línea; los transbordos más grandes y con borde negro
    private Circle circuloEstacion(Estacion e, boolean apagada) {
        Point2D p = posiciones.get(e);
        Circle c = new Circle(p.getX(), p.getY(), 5, Color.WHITE);
        c.setStrokeWidth(3);
        if (red.esEstacionDeTransbordo(e)) {
            c.setRadius(8);
            c.setStroke(Color.BLACK);
        } else {
            c.setStroke(Color.web(red.getLineas(e).get(0).getColor()));
        }
        if (apagada) {
            c.setOpacity(0.5);
        }
        c.setCursor(Cursor.HAND);
        Tooltip.install(c, new Tooltip(e.getNombre()));
        c.setOnMouseClicked(new ClicEstacion(e));
        return c;
    }

    /*
     * Nombre de la estación. La posición (E, O, S, NE...) viene en estaciones.csv y la elegimos a mano
     * para que no se pisen los nombres. VN y VS son en vertical.
     */
    private Text nombre(Estacion e, boolean enRuta, boolean apagada) {
        Point2D p = posiciones.get(e);
        Text t = new Text(e.getNombre());
        if (enRuta || red.esEstacionDeTransbordo(e)) {
            t.setFont(Font.font("System", FontWeight.BOLD, 12));
        } else {
            t.setFont(Font.font("System", 12));
        }
        if (apagada) {
            t.setFill(Color.GRAY);
        }
        t.setTextOrigin(VPos.CENTER);
        t.setMouseTransparent(true);
        double ancho = t.getLayoutBounds().getWidth();
        double sep = 12; // separación entre la estación y el texto
        double x = p.getX() + sep;           // por defecto a la derecha (E)
        double y = p.getY();
        String pos = e.getPosicionEtiqueta();
        if (pos.equals("O")) {
            x = p.getX() - sep - ancho;
        } else if (pos.equals("S")) {
            x = p.getX() - ancho / 2;
            y = p.getY() + sep + 4;
        } else if (pos.equals("NE")) {
            y = p.getY() - sep;
        } else if (pos.equals("NO")) {
            x = p.getX() - sep - ancho;
            y = p.getY() - sep;
        } else if (pos.equals("SO")) {
            x = p.getX() - sep - ancho;
            y = p.getY() + sep;
        } else if (pos.equals("VN") || pos.equals("VS")) {
            // girado 90º: setRotate gira sobre el centro del texto, así que lo centramos encima o debajo
            x = p.getX() - ancho / 2;
            if (pos.equals("VN")) {
                y = p.getY() - sep - ancho / 2;
            } else {
                y = p.getY() + sep + ancho / 2;
            }
            t.setRotate(-90);
        }
        t.setX(x);
        t.setY(y);
        return t;
    }

    // Círculo con "!": rojo si la incidencia impide el paso y naranja si solo retrasa
    private Node marcaIncidencia(Incidencia i) {
        Point2D p = posiciones.get(i.getEstacion());
        if (i.getTipo().esDeTramo()) {
            p = p.midpoint(posiciones.get(i.getEstacion2())); // en mitad del tramo
        } else {
            p = p.add(12, -12);
        }
        Color color = COLOR_INCIDENCIA;
        if (i.getTipo().bloquea()) {
            color = COLOR_CORTE;
        }
        Node marca = letraEnCirculo(p, "!", color, 8);
        Tooltip.install(marca, new Tooltip(i.getResumen()));
        return marca;
    }

    private Node marca(Estacion e, String letra, Color color) {
        Node m = letraEnCirculo(posiciones.get(e), letra, color, 11);
        m.setMouseTransparent(true);
        return m;
    }

    private static Group letraEnCirculo(Point2D p, String letra, Color color, double radio) {
        Circle c = new Circle(p.getX(), p.getY(), radio, color);
        c.setStroke(Color.WHITE);
        c.setStrokeWidth(2);
        Text t = new Text(letra);
        t.setFont(Font.font("System", FontWeight.BOLD, 12));
        t.setFill(Color.WHITE);
        t.setTextOrigin(VPos.CENTER);
        t.setX(p.getX() - t.getLayoutBounds().getWidth() / 2);
        t.setY(p.getY());
        return new Group(c, t);
    }

    // Leyenda que va debajo del mapa
    Node crearLeyenda() {
        HBox leyenda = new HBox(12);
        leyenda.setAlignment(Pos.CENTER_LEFT);
        for (Linea l : Linea.values()) {
            Label etiqueta = new Label(l.name());
            etiqueta.setGraphic(new Rectangle(18, 5, Color.web(l.getColor())));
            leyenda.getChildren().add(etiqueta);
        }
        Label explorada = new Label("Explorada por A*");
        explorada.setGraphic(new Circle(7, COLOR_EXPLORADA));
        leyenda.getChildren().add(explorada);
        Label incidencia = new Label("Incidencia");
        incidencia.setGraphic(new Circle(6, COLOR_INCIDENCIA));
        leyenda.getChildren().add(incidencia);
        CheckBox casilla = new CheckBox("Ver nodos explorados");
        casilla.setSelected(true);
        casilla.setOnAction(new CambioExplorados(casilla));
        leyenda.getChildren().add(casilla);
        return leyenda;
    }

    // ====================== EVENTOS ======================

    private final class AlCambiarTamano implements InvalidationListener {
        @Override
        public void invalidated(Observable o) {
            dibujar();
        }
    }

    // Zoom con la rueda alrededor del ratón: el punto que está debajo del ratón no se mueve
    private final class Rueda implements EventHandler<ScrollEvent> {
        @Override
        public void handle(ScrollEvent ev) {
            double factor = 1.15;
            if (ev.getDeltaY() < 0) {
                factor = 1 / 1.15;
            }
            double nuevo = Math.max(0.7, Math.min(6, zoom * factor)); // zoom entre 0,7 y 6
            double real = nuevo / zoom;
            moverX = ev.getX() - real * (ev.getX() - moverX);
            moverY = ev.getY() - real * (ev.getY() - moverY);
            zoom = nuevo;
            dibujar();
        }
    }

    // Al pulsar guardamos dónde estaba el ratón y al arrastrar movemos el mapa lo mismo que el ratón
    private final class Arrastre implements EventHandler<MouseEvent> {
        @Override
        public void handle(MouseEvent ev) {
            if (ev.getEventType() == MouseEvent.MOUSE_DRAGGED) {
                moverX = moverX + ev.getX() - ratonX;
                moverY = moverY + ev.getY() - ratonY;
                dibujar();
            }
            ratonX = ev.getX();
            ratonY = ev.getY();
        }
    }

    // Clic en una estación (sin haber arrastrado): menú con origen, destino o incidencia
    private final class ClicEstacion implements EventHandler<MouseEvent> {
        private final Estacion estacion;

        ClicEstacion(Estacion estacion) {
            this.estacion = estacion;
        }

        @Override
        public void handle(MouseEvent ev) {
            if (ev.isStillSincePress()) {
                MenuItem salir = new MenuItem("Salir desde aquí");
                salir.setOnAction(new OpcionMenu(estacion, 0));
                MenuItem llegar = new MenuItem("Llegar aquí");
                llegar.setOnAction(new OpcionMenu(estacion, 1));
                MenuItem incidencia = new MenuItem("Añadir incidencia");
                incidencia.setOnAction(new OpcionMenu(estacion, 2));
                new ContextMenu(salir, llegar, incidencia).show((Node) ev.getSource(), ev.getScreenX(), ev.getScreenY());
            }
        }
    }

    // opcion: 0 = origen, 1 = destino, 2 = incidencia
    private final class OpcionMenu implements EventHandler<ActionEvent> {
        private final Estacion estacion;
        private final int opcion;

        OpcionMenu(Estacion estacion, int opcion) {
            this.estacion = estacion;
            this.opcion = opcion;
        }

        @Override
        public void handle(ActionEvent ev) {
            if (opcion == 0) {
                acciones.elegirOrigen(estacion);
            } else if (opcion == 1) {
                acciones.elegirDestino(estacion);
            } else {
                acciones.anadirIncidenciaEn(estacion);
            }
        }
    }

    private final class CambioExplorados implements EventHandler<ActionEvent> {
        private final CheckBox casilla;

        CambioExplorados(CheckBox casilla) {
            this.casilla = casilla;
        }

        @Override
        public void handle(ActionEvent ev) {
            verExplorados = casilla.isSelected();
            dibujar();
        }
    }
}
