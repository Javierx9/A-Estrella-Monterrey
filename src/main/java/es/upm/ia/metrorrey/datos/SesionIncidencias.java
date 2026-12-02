package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.incidencias.Reporte;
import es.upm.ia.metrorrey.modelo.Red;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.List;

/** Sesión de lectura y edición de los reportes de incidencias.
 * Exige una carga válida y detecta modificaciones externas antes de guardar.
 */
public final class SesionIncidencias {
    private static final Object BLOQUEO_LOCAL = new Object();
    private final Path fichero;
    private final Red red;
    private byte[] version;
    private boolean cargada;

    // Guardamos la ruta normalizada y la red que se usará para validar las incidencias.
    public SesionIncidencias(Path fichero, Red red) {
        if (fichero == null || red == null) {
            throw new IllegalArgumentException("Faltan el fichero o la red de incidencias");
        }
        this.fichero = fichero.toAbsolutePath().normalize();
        this.red = red;
    }

    /** Si la lectura falla, la sesión queda marcada como no cargada.
     *De esta forma no se puede guardar encima de un fichero que no se ha leído bien.
     * Conservamos los bytes leídos para detectar si otro proceso cambia el fichero después.
	 */
    public synchronized List<Reporte> cargar() throws IOException {
        cargada = false;
        byte[] leida = RepositorioIncidencias.leerBytes(fichero);
        List<Reporte> reportes = RepositorioIncidencias.leer(leida, red, fichero);
        version = leida;
        cargada = true;
        return reportes;
    }

    // Solo se puede guardar después de una carga correcta y si el archivo no ha cambiado.
    public synchronized void guardar(List<Reporte> reportes) throws IOException {
        if (!cargada) {
            throw new IOException("Hay que cargar correctamente las incidencias antes de guardarlas");
        }
        RepositorioIncidencias.validar(reportes, red);
        byte[] nueva = RepositorioIncidencias.serializar(reportes);
        synchronized (BLOQUEO_LOCAL) {
            Files.createDirectories(fichero.getParent());
            Path bloqueo = fichero.resolveSibling(fichero.getFileName() + ".lock");
            try (FileChannel canal = FileChannel.open(bloqueo, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 FileLock cerrojo = canal.lock()) {
                // Si la versión es distinta, evitamos sobrescribir los cambios de otra ventana.
                if (!Arrays.equals(version, RepositorioIncidencias.leerBytes(fichero))) {
                    cargada = false;
                    throw new IOException("Otra instancia ha modificado las incidencias. Recarga antes de editar");
                }
                RepositorioIncidencias.guardarBytes(fichero, nueva);
                version = nueva;
            }
        }
    }
}
