package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.incidencias.Canje;
import es.upm.ia.metrorrey.incidencias.CanjePuntos;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

// Guarda los canjes de puntos en un CSV local.

public final class RepositorioCanjes {

    private static final String CABECERA = "usuario,canje,fecha";
    private static final Object BLOQUEO_LOCAL = new Object();

    private RepositorioCanjes() {
    }

    /**Devuelve los canjes guardados, o una lista vacía si el fichero todavía no existe.
     *Si todavía no hay fichero, no hay nada que convertir desde el CSV.
	 */
    public static List<Canje> cargar(Path fichero) throws IOException {
        if (fichero == null) {
            throw new IllegalArgumentException("Falta el fichero de canjes");
        }
        return leer(RepositorioIncidencias.leerBytes(fichero), fichero);
    }

    // Convertimos las filas del CSV en objetos Canje, indicando dónde está el dato incorrecto.
    private static List<Canje> leer(byte[] bytes, Path fichero) throws IOException {
        List<Canje> canjes = new ArrayList<Canje>();
        if (bytes != null) {
            String texto = new String(bytes, StandardCharsets.UTF_8);
            try (BufferedReader lector = new BufferedReader(new StringReader(texto))) {
                for (Csv.Fila f : Csv.leer(lector)) {
                    try {
                        canjes.add(new Canje(f.get("usuario"), CanjePuntos.valueOf(f.get("canje")), f.get("fecha")));
                    } catch (IllegalArgumentException e) {
                        throw new IOException("Canje no válido en la línea " + f.getNumeroLinea() + " de " + fichero
                                + ": " + e.getMessage(), e);
                    }
                }
            }
        }
        return canjes;
    }

	/** Añade un canje al fichero.
     * Devuelve todos los canjes guardados, incluido el nuevo.
     */
    public static List<Canje> anadir(Path fichero, Canje canje) throws IOException {
        if (fichero == null || canje == null) {
            throw new IllegalArgumentException("Faltan el fichero o el canje");
        }
        Path destino = fichero.toAbsolutePath().normalize();
        List<Canje> canjes;
        synchronized (BLOQUEO_LOCAL) {
            Files.createDirectories(destino.getParent());
            Path bloqueo = destino.resolveSibling(destino.getFileName() + ".lock");
            try (FileChannel canal = FileChannel.open(bloqueo, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 FileLock cerrojo = canal.lock()) {
                canjes = cargar(destino);
                canjes.add(canje);
                RepositorioIncidencias.guardarBytes(destino, serializar(canjes));
            }
        }
        return canjes;
    }

    // Preparamos la cabecera y una fila por cada canje para guardarlo en UTF-8.
    static byte[] serializar(List<Canje> canjes) {
        List<String> lineas = new ArrayList<String>();
        lineas.add(CABECERA);
        for (Canje c : canjes) {
            List<String> campos = new ArrayList<String>();
            campos.add(c.getUsuario());
            campos.add(c.getRecompensa().name());
            campos.add(c.getFecha());
            lineas.add(Csv.escribirFila(campos));
        }
        return (String.join(System.lineSeparator(), lineas) + System.lineSeparator()).getBytes(StandardCharsets.UTF_8);
    }
}
