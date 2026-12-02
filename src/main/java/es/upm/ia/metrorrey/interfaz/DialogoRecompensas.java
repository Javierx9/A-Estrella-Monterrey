package es.upm.ia.metrorrey.interfaz;

import es.upm.ia.metrorrey.incidencias.AccionRecompensa;
import es.upm.ia.metrorrey.incidencias.Canje;
import es.upm.ia.metrorrey.incidencias.CanjePuntos;
import es.upm.ia.metrorrey.incidencias.Movimiento;
import es.upm.ia.metrorrey.incidencias.Reporte;
import es.upm.ia.metrorrey.incidencias.SistemaPuntos;
import es.upm.ia.metrorrey.incidencias.Usuario;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.util.ArrayList;
import java.util.List;

/*
 * Ventana de los puntos del usuario elegido: saldo, historial, clasificación y recompensas
 * Devuelve la recompensa que se quiere canjear, o null si se cierra sin canjear
 * El canje de verdad (comprobar saldo y guardarlo) lo hace la ventana principal
 */
final class DialogoRecompensas extends Dialog<CanjePuntos> {

    DialogoRecompensas(String hojaEstilos, Usuario usuario, List<Usuario> usuarios, List<Reporte> reportes,
                       List<Canje> canjes) {
        setTitle("Recompensas");
        setHeaderText("Puntos de " + usuario.getNombre());
        getDialogPane().getStylesheets().add(hojaEstilos);
        getDialogPane().getButtonTypes().add(new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE));
        setResultConverter(new SinCanje());

        VBox contenido = new VBox(6);
        contenido.setPadding(new Insets(5));

        if (usuario.ganaPuntos()) {
            contenido.getChildren().add(titulo("Saldo: " + SistemaPuntos.saldo(usuario, reportes, canjes) + " puntos"));
            int reales = SistemaPuntos.reportesReales(usuario.getId(), reportes);
            int falsos = SistemaPuntos.reportesFalsos(usuario.getId(), reportes);
            String reputacion = "Reportes comprobados: " + reales + " reales y " + falsos + " falsos";
            if (SistemaPuntos.esFiable(usuario.getId(), reportes)) {
                reputacion = reputacion + " (usuario fiable)";
            }
            contenido.getChildren().add(new Label(reputacion));

            contenido.getChildren().add(titulo("Historial"));
            List<Movimiento> movimientos = SistemaPuntos.movimientos(usuario, reportes, canjes);
            if (movimientos.isEmpty()) {
                contenido.getChildren().add(new Label("Todavía no tienes puntos."));
            }
            for (Movimiento m : movimientos) {
                Label l = new Label(m.getPuntosConSigno() + "  " + m.getConcepto() + " (" + m.getDetalle() + ")");
                l.setWrapText(true);
                contenido.getChildren().add(l);
            }
        } else {
            contenido.getChildren().add(new Label("El personal y el administrador no tienen puntos."));
        }

        contenido.getChildren().add(titulo("Clasificación"));
        List<Usuario> ordenados = ordenarPorPuntos(usuarios, reportes, canjes);
        for (int i = 0; i < ordenados.size(); i++) {
            Usuario u = ordenados.get(i);
            contenido.getChildren().add(new Label((i + 1) + ". " + u.getNombre() + ": "
                    + SistemaPuntos.saldo(u, reportes, canjes) + " puntos"));
        }

        contenido.getChildren().add(titulo("Canjear"));
        for (CanjePuntos recompensa : CanjePuntos.values()) {
            Label nombre = new Label(recompensa.getNombre() + " (" + recompensa.getPuntos() + " puntos)");
            Region hueco = new Region();
            HBox.setHgrow(hueco, Priority.ALWAYS); // empuja el botón a la derecha
            Button canjear = new Button("Canjear");
            canjear.setDisable(!SistemaPuntos.puedeCanjear(usuario, recompensa, reportes, canjes));
            canjear.setOnAction(new Canjear(recompensa));
            HBox fila = new HBox(10, nombre, hueco, canjear);
            fila.setAlignment(Pos.CENTER_LEFT);
            contenido.getChildren().add(fila);
        }

        contenido.getChildren().add(titulo("Cómo se ganan puntos"));
        for (AccionRecompensa a : AccionRecompensa.values()) {
            contenido.getChildren().add(new Label(a.getPuntosConSigno() + "  " + a.getAccion()));
        }

        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(480, 450);
        getDialogPane().setContent(scroll);
    }

    // Usuarios que ganan puntos, de más a menos puntos (ordenación por inserción)
    private static List<Usuario> ordenarPorPuntos(List<Usuario> usuarios, List<Reporte> reportes, List<Canje> canjes) {
        List<Usuario> lista = new ArrayList<Usuario>();
        for (Usuario u : usuarios) {
            if (u.ganaPuntos()) {
                int puntos = SistemaPuntos.saldo(u, reportes, canjes);
                int j = lista.size();
                while (j > 0 && SistemaPuntos.saldo(lista.get(j - 1), reportes, canjes) < puntos) {
                    j--;
                }
                lista.add(j, u);
            }
        }
        return lista;
    }

    private static Label titulo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("titulo");
        l.setPadding(new Insets(8, 0, 0, 0));
        return l;
    }

    // Botón "Canjear": la recompensa pasa a ser el resultado del diálogo y se cierra
    private final class Canjear implements EventHandler<ActionEvent> {
        private final CanjePuntos recompensa;

        Canjear(CanjePuntos recompensa) {
            this.recompensa = recompensa;
        }

        @Override
        public void handle(ActionEvent ev) {
            setResult(recompensa);
            close();
        }
    }

    // El botón "Cerrar" no canjea nada
    private static final class SinCanje implements Callback<ButtonType, CanjePuntos> {
        @Override
        public CanjePuntos call(ButtonType boton) {
            return null;
        }
    }
}
