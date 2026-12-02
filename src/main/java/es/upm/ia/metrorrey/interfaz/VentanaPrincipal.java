package es.upm.ia.metrorrey.interfaz;

import es.upm.ia.metrorrey.Formato;
import es.upm.ia.metrorrey.busqueda.AEstrella;
import es.upm.ia.metrorrey.busqueda.Contexto;
import es.upm.ia.metrorrey.busqueda.Heuristica;
import es.upm.ia.metrorrey.busqueda.HeuristicaNula;
import es.upm.ia.metrorrey.busqueda.HeuristicaTiempoMinimo;
import es.upm.ia.metrorrey.busqueda.Itinerario;
import es.upm.ia.metrorrey.busqueda.ResultadoBusqueda;
import es.upm.ia.metrorrey.clima.CondicionClima;
import es.upm.ia.metrorrey.clima.LecturaClima;
import es.upm.ia.metrorrey.clima.ServicioClima;
import es.upm.ia.metrorrey.datos.CargadorUsuarios;
import es.upm.ia.metrorrey.datos.RepositorioCanjes;
import es.upm.ia.metrorrey.datos.SesionIncidencias;
import es.upm.ia.metrorrey.incidencias.Canje;
import es.upm.ia.metrorrey.incidencias.CanjePuntos;
import es.upm.ia.metrorrey.incidencias.EstadoReporte;
import es.upm.ia.metrorrey.incidencias.Incidencia;
import es.upm.ia.metrorrey.incidencias.Reporte;
import es.upm.ia.metrorrey.incidencias.SistemaPuntos;
import es.upm.ia.metrorrey.incidencias.Usuario;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Red;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.io.IOException;
import java.nio.file.Path;
import java.text.Collator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/*
 * Ventana principal. Controles a la izquierda, mapa en el centro y resultado a la derecha.
 *
 * Todos los botones y desplegables llaman a handle(), y ahí miramos con getSource() cuál ha sido.
 * Cada vez que cambia algo que afecta a la ruta se llama a recalcular(), que ejecuta A*.
 */
public final class VentanaPrincipal implements EventHandler<ActionEvent>, InvalidationListener, AccionesUsuario {

    private final Red red;
    private final AEstrella aEstrella;
    private final ServicioClima servicioClima;
    private final SesionIncidencias sesionIncidencias; // lee y guarda incidencias.csv
    private final Path ficheroCanjes;                  // canjes.csv
    private final String hojaEstilos;

    private final ObservableList<Estacion> estaciones;  // ordenadas por nombre para los desplegables
    private final ObservableList<Reporte> reportes = FXCollections.observableArrayList();
    private final List<Usuario> usuarios;
    private List<Canje> canjes = new ArrayList<Canje>();
    private boolean incidenciasCargadas = false;
    private CondicionClima clima = CondicionClima.DESPEJADO;

    // Controles
    private final BorderPane raiz = new BorderPane();
    private final ComboBox<Estacion> comboOrigen;
    private final ComboBox<Estacion> comboDestino;
    private final Button botonIntercambiar = new Button("Intercambiar");
    private final CheckBox checkMovilidad = new CheckBox("Movilidad reducida");
    private final Spinner<Integer> spinnerTransbordo = new Spinner<Integer>(0, 10, 0); // minutos
    private final ComboBox<Heuristica> comboHeuristica = new ComboBox<Heuristica>();
    private final ComboBox<OpcionClima> comboClima = new ComboBox<OpcionClima>(
            FXCollections.observableArrayList(OpcionClima.values()));
    private final Label etiquetaClima = new Label();
    private final ComboBox<Usuario> comboUsuario;
    private final Label etiquetaSaldo = new Label();
    private final Button botonRecompensas = new Button("Recompensas");
    private final ListView<Reporte> listaIncidencias = new ListView<Reporte>(reportes);
    private final Label estadoIncidencias = new Label();
    private final Button botonCentrar = new Button("Centrar mapa");

    // Botones de las incidencias. Cada rol (usuario, personal, administrador) ve los suyos
    private final Button botonReportar = new Button("Reportar");
    private final Button botonRetirar = new Button("Retirar");
    private final Button botonConfirmar = new Button("Sigue ahí");
    private final Button botonContradecir = new Button("Ya no está");
    private final Button botonComprobada = new Button("Comprobada");
    private final Button botonNoEncontrada = new Button("No encontrada");
    private final Button botonPedirComprobacion = new Button("Pedir comprobación");
    private final Button botonResuelta = new Button("Resuelta");
    private final Button botonFalsa = new Button("Falsa");
    // FlowPane para que los botones bajen a otra fila si no caben
    private final FlowPane filaUsuario = new FlowPane(6, 6, botonConfirmar, botonContradecir);
    private final FlowPane filaPersonal = new FlowPane(6, 6, botonComprobada, botonNoEncontrada);
    private final FlowPane filaAdmin = new FlowPane(6, 6, botonPedirComprobacion, botonResuelta, botonFalsa);

    private final MapaView mapa;
    private final PanelResultado panelResultado;
    private boolean listo = false; // para no calcular rutas mientras se construye la ventana

    public VentanaPrincipal(Red red, Path ficheroIncidencias, ServicioClima servicioClima) {
        this.red = red;
        this.aEstrella = new AEstrella(red);
        this.servicioClima = servicioClima;
        this.sesionIncidencias = new SesionIncidencias(ficheroIncidencias, red);
        this.ficheroCanjes = ficheroIncidencias.toAbsolutePath().resolveSibling("canjes.csv");
        this.hojaEstilos = VentanaPrincipal.class.getResource("/estilos/app.css").toExternalForm();
        this.estaciones = FXCollections.observableArrayList(ordenarPorNombre(red.getEstaciones()));
        this.usuarios = cargarUsuarios(red);

        comboOrigen = comboEstacion("Origen");
        comboDestino = comboEstacion("Destino");
        comboUsuario = new ComboBox<Usuario>(FXCollections.observableArrayList(usuarios));
        comboUsuario.setValue(usuarios.get(0));
        aplicarRutaHabitual(usuarios.get(0));
        comboHeuristica.getItems().add(new HeuristicaTiempoMinimo(red.getVelocidadMaximaMs()));
        comboHeuristica.getItems().add(new HeuristicaNula());
        comboHeuristica.setValue(comboHeuristica.getItems().get(0));

        mapa = new MapaView(red);
        mapa.setAcciones(this);
        panelResultado = new PanelResultado();
        panelResultado.setAcciones(this);

        raiz.getStylesheets().add(hojaEstilos);
        raiz.setLeft(panelIzquierdo());
        raiz.setCenter(zonaMapa());
        raiz.setRight(panelResultado);

        registrarEventos();
        cargarIncidencias();
        listo = true;
        recalcular();
    }

    // App usa esto para meter la ventana en la escena
    public Parent raiz() {
        return raiz;
    }

    // App lo llama cuando la ventana ya se ve: hace la primera consulta del clima
    public void iniciar() {
        comboClima.setValue(OpcionClima.AUTOMATICO);
    }

    // ====================== CONSTRUCCIÓN DE LA VENTANA ======================

    private Node panelIzquierdo() {
        comboOrigen.setMaxWidth(Double.MAX_VALUE);
        comboDestino.setMaxWidth(Double.MAX_VALUE);
        comboHeuristica.setMaxWidth(Double.MAX_VALUE);
        comboClima.setMaxWidth(Double.MAX_VALUE);
        comboUsuario.setMaxWidth(Double.MAX_VALUE);
        spinnerTransbordo.setPrefWidth(80);
        etiquetaClima.setWrapText(true);
        etiquetaSaldo.setWrapText(true);
        estadoIncidencias.setWrapText(true);
        estadoIncidencias.getStyleClass().add("aviso");
        listaIncidencias.setPrefHeight(150);
        listaIncidencias.setPlaceholder(new Label("No hay incidencias"));
        listaIncidencias.setCellFactory(new FabricaCeldas());

        HBox transbordo = new HBox(8, new Label("Minutos por transbordo"), spinnerTransbordo);
        transbordo.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(6,
                titulo("Trayecto"), comboOrigen, comboDestino, botonIntercambiar,
                new Separator(),
                titulo("Opciones"), checkMovilidad, transbordo, new Label("Heurística"), comboHeuristica,
                new Separator(),
                titulo("Clima"), comboClima, etiquetaClima,
                new Separator(),
                titulo("Usuario"), comboUsuario, etiquetaSaldo, botonRecompensas,
                new Separator(),
                titulo("Incidencias"), listaIncidencias, new HBox(6, botonReportar, botonRetirar),
                filaUsuario, filaPersonal, filaAdmin, estadoIncidencias);
        panel.setPadding(new Insets(10));

        ScrollPane scroll = new ScrollPane(panel);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(300);
        return scroll;
    }

    private static Label titulo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("titulo");
        return l;
    }

    // Desplegable de estaciones con los círculos de color de sus líneas (ver CeldaEstacion)
    private ComboBox<Estacion> comboEstacion(String texto) {
        ComboBox<Estacion> combo = new ComboBox<Estacion>(estaciones);
        combo.setPromptText(texto);
        combo.setVisibleRowCount(15);
        combo.setCellFactory(new CeldaEstacion.Fabrica(red));
        combo.setButtonCell(new CeldaEstacion(red, texto));
        return combo;
    }

    // Mapa con el botón de centrar y la leyenda debajo
    private Node zonaMapa() {
        // FlowPane: si no cabe todo en una fila, la leyenda baja a la siguiente
        FlowPane abajo = new FlowPane(15, 6, botonCentrar, mapa.crearLeyenda());
        abajo.setAlignment(Pos.CENTER_LEFT);
        VBox zona = new VBox(8, mapa, abajo);
        VBox.setVgrow(mapa, Priority.ALWAYS);
        zona.setPadding(new Insets(10));
        return zona;
    }

    private void registrarEventos() {
        Node[] controles = {comboOrigen, comboDestino, botonIntercambiar, checkMovilidad, comboHeuristica,
            comboClima, comboUsuario, botonRecompensas, botonCentrar, botonReportar, botonRetirar, botonConfirmar,
            botonContradecir, botonComprobada, botonNoEncontrada, botonPedirComprobacion, botonResuelta, botonFalsa};
        for (Node c : controles) {
            if (c instanceof Button) {
                ((Button) c).setOnAction(this);
            } else if (c instanceof ComboBox) {
                ((ComboBox<?>) c).setOnAction(this);
            } else {
                ((CheckBox) c).setOnAction(this);
            }
        }
        // El spinner y la selección de la lista no tienen setOnAction: se escuchan con un listener
        spinnerTransbordo.valueProperty().addListener(this);
        listaIncidencias.getSelectionModel().selectedItemProperty().addListener(this);
    }

    // ====================== EVENTOS ======================

    @Override
    public void handle(ActionEvent evento) {
        Object control = evento.getSource();
        if (control == botonIntercambiar) {
            Estacion aux = comboOrigen.getValue();
            comboOrigen.setValue(comboDestino.getValue());
            comboDestino.setValue(aux);
        } else if (control == comboClima) {
            cambiarClima();
        } else if (control == comboUsuario) {
            aplicarRutaHabitual(comboUsuario.getValue());
            actualizarIncidencias();
        } else if (control == botonRecompensas) {
            abrirRecompensas();
        } else if (control == botonCentrar) {
            mapa.restablecerVista();
        } else if (control == botonReportar) {
            abrirDialogoIncidencia(null);
        } else if (control instanceof Button) {
            accionSobreReporte(control); // el resto de botones actúan sobre el reporte seleccionado
        } else {
            recalcular(); // origen, destino, heurística o movilidad reducida
        }
    }

    // Spinner de transbordos o cambio de selección en la lista de incidencias
    @Override
    public void invalidated(Observable propiedad) {
        if (propiedad == spinnerTransbordo.valueProperty()) {
            recalcular();
        } else {
            actualizarBotones();
        }
    }

    // Métodos de AccionesUsuario: los usan el mapa y el panel de resultados
    @Override
    public void elegirOrigen(Estacion estacion) {
        comboOrigen.setValue(estacion);
    }

    @Override
    public void elegirDestino(Estacion estacion) {
        comboDestino.setValue(estacion);
    }

    @Override
    public void anadirIncidenciaEn(Estacion estacion) {
        abrirDialogoIncidencia(estacion);
    }

    // ====================== RUTA ======================

    // Ejecuta A* con lo que haya en los controles y enseña el resultado en el mapa y en el panel
    private void recalcular() {
        if (listo) {
            Estacion origen = comboOrigen.getValue();
            Estacion destino = comboDestino.getValue();
            List<Incidencia> activas = SistemaPuntos.incidenciasQueAfectanALaRuta(reportes);
            if (!incidenciasCargadas) {
                // sin las incidencias no sabemos si hay tramos cortados, así que no damos ruta
                mapa.actualizar(origen, destino, null, activas);
                panelResultado.mostrarMensaje("No se han podido leer las incidencias.");
            } else if (origen == null || destino == null) {
                mapa.actualizar(origen, destino, null, activas);
                panelResultado.mostrarMensaje("Elige el origen y el destino.");
            } else {
                int penalizacion = spinnerTransbordo.getValue() * 60; // de minutos a segundos
                Contexto contexto = new Contexto(checkMovilidad.isSelected(), clima, activas, penalizacion);
                ResultadoBusqueda resultado = aEstrella.buscar(origen, destino, contexto, comboHeuristica.getValue());
                Itinerario itinerario = null;
                if (resultado.hayRuta()) {
                    itinerario = Itinerario.construir(resultado, red, contexto);
                }
                mapa.actualizar(origen, destino, resultado, activas);
                panelResultado.mostrar(resultado, itinerario, red);
            }
        }
    }

    // ====================== CLIMA ======================

    // La consulta a Open-Meteo va en otro hilo porque puede tardar y si no la ventana se congela
    private void cambiarClima() {
        OpcionClima opcion = comboClima.getValue();
        if (opcion.esAutomatica()) {
            etiquetaClima.setText("Consultando...");
            Thread hilo = new Thread(new ConsultaClima());
            hilo.setDaemon(true); // así no impide cerrar la aplicación
            hilo.start();
        } else {
            clima = opcion.getCondicion();
            etiquetaClima.setText("");
            recalcular();
        }
    }

    // Se llama desde el hilo de JavaFX cuando llega la respuesta (lectura o error es null)
    private void climaRecibido(LecturaClima lectura, String error) {
        // si mientras tanto se ha elegido un clima a mano, la respuesta ya no sirve
        if (comboClima.getValue() == OpcionClima.AUTOMATICO) {
            if (error != null) {
                clima = CondicionClima.DESPEJADO;
                etiquetaClima.setText("No se ha podido consultar (" + error + "). Se usa despejado.");
            } else {
                clima = lectura.getCondicion();
                etiquetaClima.setText(clima.getEtiqueta() + ", " + Formato.decimal(lectura.getTemperaturaC(), 1)
                        + " °C");
            }
            recalcular();
        }
    }

    private final class ConsultaClima implements Runnable {
        @Override
        public void run() {
            LecturaClima lectura = null;
            String error = null;
            try {
                lectura = servicioClima.consultar();
            } catch (Exception e) {
                error = ServicioClima.explicarError(e);
            }
            // la interfaz solo se puede tocar desde el hilo de JavaFX
            Platform.runLater(new ClimaRecibido(lectura, error));
        }
    }

    private final class ClimaRecibido implements Runnable {
        private final LecturaClima lectura;
        private final String error;

        ClimaRecibido(LecturaClima lectura, String error) {
            this.lectura = lectura;
            this.error = error;
        }

        @Override
        public void run() {
            climaRecibido(lectura, error);
        }
    }

    // ====================== USUARIOS E INCIDENCIAS ======================

    private static List<Usuario> cargarUsuarios(Red red) {
        List<Usuario> leidos;
        try {
            leidos = CargadorUsuarios.cargarDesdeRecursos();
            CargadorUsuarios.validarRutas(leidos, red);
        } catch (IOException | IllegalArgumentException e) {
            // usuarios.csv va dentro de la aplicación, así que si falla es un error nuestro
            throw new IllegalStateException("No se pueden leer los usuarios: " + e.getMessage(), e);
        }
        return leidos;
    }

    // Los usuarios normales tienen una ruta habitual que se pone al elegirlos
    private void aplicarRutaHabitual(Usuario usuario) {
        if (usuario.tieneRuta()) {
            comboOrigen.setValue(red.getEstacion(usuario.getOrigen()));
            comboDestino.setValue(red.getEstacion(usuario.getDestino()));
        }
    }

    // Lee incidencias.csv y canjes.csv
    private void cargarIncidencias() {
        try {
            reportes.setAll(sesionIncidencias.cargar());
            canjes = RepositorioCanjes.cargar(ficheroCanjes);
            incidenciasCargadas = true;
            estadoIncidencias.setText("");
        } catch (IOException | IllegalArgumentException e) {
            incidenciasCargadas = false;
            estadoIncidencias.setText("Error al leer las incidencias: " + e.getMessage());
        }
        actualizarIncidencias();
    }

    // Guarda la lista nueva de reportes. Si falla (por ejemplo porque otra ventana ha cambiado
    // el fichero) se vuelve a leer para quedarnos con lo que hay guardado.
    private void guardarReportes(List<Reporte> nuevos, String mensaje) {
        try {
            sesionIncidencias.guardar(nuevos);
            reportes.setAll(nuevos);
            estadoIncidencias.setText(mensaje);
        } catch (IOException | IllegalArgumentException e) {
            cargarIncidencias();
            estadoIncidencias.setText("No se ha podido guardar: " + e.getMessage());
        }
        actualizarIncidencias();
        recalcular();
    }

    private void abrirDialogoIncidencia(Estacion estacion) {
        if (incidenciasCargadas) {
            DialogoIncidencia dialogo = new DialogoIncidencia(red, estaciones, estacion, hojaEstilos);
            dialogo.initOwner(raiz.getScene().getWindow());
            dialogo.showAndWait();
            Incidencia nueva = dialogo.getResult(); // null si se cancela
            if (nueva != null) {
                reportar(nueva);
            }
        }
    }

    private void reportar(Incidencia nueva) {
        Usuario usuario = comboUsuario.getValue();
        try {
            int antes = reportes.size();
            List<Reporte> nuevos = SistemaPuntos.reportar(reportes, nueva, usuario);
            String mensaje = "Reporte enviado. Queda pendiente hasta que lo confirmen otros usuarios.";
            if (!usuario.ganaPuntos()) {
                mensaje = "Incidencia registrada.";
            } else if (nuevos.size() == antes) {
                mensaje = "Ya estaba reportada: cuenta como confirmación.";
            }
            guardarReportes(nuevos, mensaje);
        } catch (IllegalArgumentException e) {
            estadoIncidencias.setText(e.getMessage());
        }
    }

    // Botones que actúan sobre el reporte seleccionado. SistemaPuntos comprueba si el usuario
    // puede hacerlo y devuelve la lista nueva (o lanza una excepción si no puede).
    private void accionSobreReporte(Object boton) {
        int i = listaIncidencias.getSelectionModel().getSelectedIndex();
        Usuario u = comboUsuario.getValue();
        try {
            List<Reporte> nuevos;
            if (boton == botonRetirar) {
                nuevos = SistemaPuntos.retirar(reportes, i, u);
            } else if (boton == botonConfirmar) {
                nuevos = SistemaPuntos.confirmar(reportes, i, u);
            } else if (boton == botonContradecir) {
                nuevos = SistemaPuntos.contradecir(reportes, i, u);
            } else if (boton == botonPedirComprobacion) {
                nuevos = SistemaPuntos.pedirComprobacion(reportes, i, u);
            } else if (boton == botonComprobada) {
                nuevos = SistemaPuntos.responderComprobacion(reportes, i, u, true);
            } else if (boton == botonNoEncontrada) {
                nuevos = SistemaPuntos.responderComprobacion(reportes, i, u, false);
            } else if (boton == botonResuelta) {
                nuevos = SistemaPuntos.marcarResuelta(reportes, i, u);
            } else {
                nuevos = SistemaPuntos.marcarFalsa(reportes, i, u);
            }
            guardarReportes(nuevos, "Hecho: " + ((Button) boton).getText() + ".");
        } catch (IllegalArgumentException e) {
            estadoIncidencias.setText(e.getMessage());
        }
    }

    private void abrirRecompensas() {
        Usuario usuario = comboUsuario.getValue();
        DialogoRecompensas dialogo = new DialogoRecompensas(hojaEstilos, usuario, usuarios, reportes, canjes);
        dialogo.initOwner(raiz.getScene().getWindow());
        dialogo.showAndWait();
        CanjePuntos elegida = dialogo.getResult(); // null si se cierra sin canjear
        if (elegida != null) {
            try {
                Canje canje = SistemaPuntos.canjear(usuario, elegida, reportes, canjes, LocalDate.now().toString());
                canjes = RepositorioCanjes.anadir(ficheroCanjes, canje);
                estadoIncidencias.setText("Canjeado: " + elegida.getNombre());
            } catch (IOException | IllegalArgumentException e) {
                estadoIncidencias.setText("No se ha podido canjear: " + e.getMessage());
            }
            actualizarIncidencias();
        }
    }

    // Actualiza el saldo, la lista y los botones (al cambiar de usuario o de reportes)
    private void actualizarIncidencias() {
        Usuario u = comboUsuario.getValue();
        if (u.esPersonal()) {
            etiquetaSaldo.setText("Personal de la estación");
        } else if (u.esAdmin()) {
            etiquetaSaldo.setText("Administrador");
        } else {
            etiquetaSaldo.setText("Puntos: " + SistemaPuntos.saldo(u, reportes, canjes));
        }
        listaIncidencias.refresh();
        actualizarBotones();
    }

    // Activa solo lo que el usuario elegido puede hacer con el reporte seleccionado
    private void actualizarBotones() {
        Usuario u = comboUsuario.getValue();
        Reporte r = listaIncidencias.getSelectionModel().getSelectedItem();
        boolean no = !incidenciasCargadas;
        botonReportar.setDisable(no);
        botonRetirar.setDisable(no || !SistemaPuntos.puedeRetirar(r, u));
        botonConfirmar.setDisable(no || !SistemaPuntos.puedeConfirmar(r, u));
        botonContradecir.setDisable(no || !SistemaPuntos.puedeContradecir(r, u));
        botonComprobada.setDisable(no || !SistemaPuntos.puedeResponderComprobacion(r, u));
        botonNoEncontrada.setDisable(no || !SistemaPuntos.puedeResponderComprobacion(r, u));
        botonPedirComprobacion.setDisable(no || !SistemaPuntos.puedePedirComprobacion(r, u));
        botonResuelta.setDisable(no || !SistemaPuntos.puedeMarcarResuelta(r, u));
        botonFalsa.setDisable(no || !SistemaPuntos.puedeMarcarFalsa(r, u));
        // cada rol solo ve su fila (setManaged(false) hace que la oculta no ocupe hueco)
        filaUsuario.setVisible(u.ganaPuntos());
        filaUsuario.setManaged(u.ganaPuntos());
        filaPersonal.setVisible(u.esPersonal());
        filaPersonal.setManaged(u.esPersonal());
        filaAdmin.setVisible(u.esAdmin());
        filaAdmin.setManaged(u.esAdmin());
    }

    // Ordena las estaciones por nombre (inserción). Collator ordena como en español: la Á va con la A
    private static List<Estacion> ordenarPorNombre(List<Estacion> lista) {
        Collator orden = Collator.getInstance(Formato.ES);
        List<Estacion> resultado = new ArrayList<Estacion>(lista);
        for (int i = 1; i < resultado.size(); i++) {
            Estacion actual = resultado.get(i);
            int j = i - 1;
            while (j >= 0 && orden.compare(resultado.get(j).getNombre(), actual.getNombre()) > 0) {
                resultado.set(j + 1, resultado.get(j));
                j--;
            }
            resultado.set(j + 1, actual);
        }
        return resultado;
    }

    // ====================== LISTA DE INCIDENCIAS ======================

    private final class FabricaCeldas implements Callback<ListView<Reporte>, ListCell<Reporte>> {
        @Override
        public ListCell<Reporte> call(ListView<Reporte> lista) {
            return new CeldaReporte();
        }
    }

    // Cada reporte se ve como "Estado: resumen" y debajo quién lo reportó
    private final class CeldaReporte extends ListCell<Reporte> {
        @Override
        protected void updateItem(Reporte r, boolean vacia) {
            super.updateItem(r, vacia);
            getStyleClass().remove("reporte-cerrado");
            if (vacia || r == null) {
                setText(null);
            } else {
                String texto = r.getEstado().getEtiqueta() + ": " + r.getIncidencia().getResumen();
                if (r.getEstado() == EstadoReporte.PENDIENTE) {
                    texto = texto + " (" + r.getConfirmaciones().size() + "/"
                            + SistemaPuntos.confirmacionesNecesarias(r.getAutor(), reportes) + ")";
                }
                if (!r.getAutor().isEmpty()) {
                    texto = texto + "\nReportó " + nombreUsuario(r.getAutor());
                }
                setText(texto);
                setWrapText(true);
                setPrefWidth(0); // para que el texto salte de línea en vez de salir scroll horizontal
                if (!r.getEstado().estaAbierta()) {
                    getStyleClass().add("reporte-cerrado");
                }
            }
        }
    }

    private String nombreUsuario(String id) {
        String nombre = id;
        for (Usuario u : usuarios) {
            if (u.getId().equals(id)) {
                nombre = u.getNombre();
            }
        }
        return nombre;
    }
}
