package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.incidencias.Comprobacion;
import es.upm.ia.metrorrey.incidencias.EstadoReporte;
import es.upm.ia.metrorrey.incidencias.Incidencia;
import es.upm.ia.metrorrey.incidencias.Reporte;
import es.upm.ia.metrorrey.incidencias.TipoIncidencia;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Linea;
import es.upm.ia.metrorrey.modelo.Red;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** Guarda y recupera los reportes de incidencias en un fichero CSV local.
 * Las columnas principales contienen el tipo, la línea, las estaciones, el tiempo extra y la descripción.
 * Si faltan, las incidencias se leen como confirmadas y sin autor.
 */
public final class RepositorioIncidencias {

    private static final String CABECERA = "tipo,linea,estacion,estacion2,segundos,descripcion";
    private static final String CABECERA_COMPLETA = CABECERA + ",estado,autor,confirmaciones,contradicciones,comprobacion";
    private static final String SEPARADOR_USUARIOS = "|";

    private RepositorioIncidencias() {
    }

    // Antes de leer, comprobamos que tenemos tanto el fichero como la red de referencia.
	
	/** Lee los reportes guardados.
     *
     * Devuelve los reportes, o una lista vacía si el fichero no existe.
     * @throws IOException si el fichero existe pero alguna fila no es válida.
     */
    public static List<Reporte> cargar(Path fichero, Red red) throws IOException {
        if (fichero == null || red == null) {
            throw new IllegalArgumentException("Faltan el fichero o la red de incidencias");
        }
        return leer(leerBytes(fichero), red, fichero);
    }

    static byte[] leerBytes(Path fichero) throws IOException {
        byte[] bytes = null;
        try {
            bytes = Files.readAllBytes(fichero);
        } catch (java.nio.file.NoSuchFileException e) {
            // La ausencia inicial es válida; los demás errores de E/S se propagan.
        }
        return bytes;
    }

    // Leemos el contenido y convertimos cada fila en un reporte asociado a la red.
    static List<Reporte> leer(byte[] bytes, Red red, Path fichero) throws IOException {
        List<Reporte> reportes = new ArrayList<Reporte>();
        if (bytes != null) {
            String texto;
            try {
                texto = StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
            } catch (java.nio.charset.CharacterCodingException e) {
                throw new IOException("El fichero de incidencias no es UTF-8 válido: " + fichero, e);
            }
            validarCabecera(texto, fichero);
            try (BufferedReader lector = new BufferedReader(new StringReader(texto))) {
                for (Csv.Fila fila : Csv.leer(lector)) {
                    reportes.add(leerReporte(fila, red, fichero));
                }
            }
        }
        return reportes;
    }

    private static void validarCabecera(String texto, Path fichero) throws IOException {
        try (BufferedReader lector = new BufferedReader(new StringReader(texto))) {
            String linea = lector.readLine();
            if (linea != null && linea.startsWith("\uFEFF")) {
                linea = linea.substring(1);
            }
            while (linea != null && (linea.isBlank() || linea.stripLeading().startsWith("#"))) {
                linea = lector.readLine();
            }
            if (linea != null) {
                List<String> columnas;
                try {
                    columnas = Csv.separar(linea);
                } catch (IllegalArgumentException e) {
                    throw new IOException("Cabecera de incidencias no válida en " + fichero, e);
                }
                for (String requerida : CABECERA.split(",")) {
                    if (!columnas.contains(requerida)) {
                        throw new IOException("Falta la columna '" + requerida + "' en " + fichero);
                    }
                }
            }
        }
    }

    // Los campos nuevos son opcionales para poder seguir leyendo ficheros antiguos.
    private static Reporte leerReporte(Csv.Fila f, Red red, Path fichero) throws IOException {
        try {
            TipoIncidencia tipo = TipoIncidencia.valueOf(f.get("tipo"));
            Linea linea = null;
            if (!f.get("linea").isEmpty()) {
                linea = Linea.desdeTexto(f.get("linea"));
            }
            Estacion estacion = red.getEstacion(f.get("estacion"));
            Estacion estacion2 = null;
            if (!f.get("estacion2").isEmpty()) {
                estacion2 = red.getEstacion(f.get("estacion2"));
            }
            Incidencia incidencia = new Incidencia(tipo, linea, estacion, estacion2, f.entero("segundos"), f.get("descripcion"));
            validarTramo(incidencia, red);
            EstadoReporte estado = EstadoReporte.CONFIRMADA; // fichero antiguo: las incidencias ya afectaban a las rutas
            if (!f.opcional("estado").isEmpty()) {
                estado = EstadoReporte.valueOf(f.opcional("estado"));
            }
            Comprobacion comprobacion = Comprobacion.NINGUNA;
            if (!f.opcional("comprobacion").isEmpty()) {
                comprobacion = Comprobacion.valueOf(f.opcional("comprobacion"));
            }
            return new Reporte(incidencia, f.opcional("autor"), estado, separarUsuarios(f.opcional("confirmaciones")),
                    separarUsuarios(f.opcional("contradicciones")), comprobacion);
        } catch (IllegalArgumentException e) {
            throw new IOException("Incidencia no válida en la línea " + f.getNumeroLinea()
                    + " de " + fichero + ": " + e.getMessage(), e);
        }
    }

    private static List<String> separarUsuarios(String campo) {
        List<String> usuarios = new ArrayList<String>();
        if (!campo.isEmpty()) {
            for (String id : campo.split("\\" + SEPARADOR_USUARIOS, -1)) {
                usuarios.add(id);
            }
        }
        return usuarios;
    }

    // Si la incidencia afecta a un tramo, comprobamos que esa conexión exista en el mapa.
    private static void validarTramo(Incidencia incidencia, Red red) {
        if (incidencia.getTipo().esDeTramo()) {
            boolean encontrado = false;
            List<Arista> sucesores = red.getSucesores(new Estado(incidencia.getEstacion(), incidencia.getLinea()));
            int i = 0;
            while (i < sucesores.size() && !encontrado) {
                encontrado = incidencia.afectaTramo(sucesores.get(i));
                i++;
            }
            if (!encontrado) {
                throw new IllegalArgumentException("El tramo de la incidencia no existe en la red: " + incidencia.getUbicacion());
            }
        }
    }

    // Esta validación también se aplica a los reportes que se añaden desde la aplicación.
    static void validar(List<Reporte> reportes, Red red) {
        if (reportes == null) {
            throw new IllegalArgumentException("Falta la lista de reportes");
        }
        for (Reporte reporte : reportes) {
            if (reporte == null) {
                throw new IllegalArgumentException("La lista de reportes contiene un elemento nulo");
            }
            Incidencia incidencia = reporte.getIncidencia();
            if (red.getEstacion(incidencia.getEstacion().getId()) != incidencia.getEstacion()
                    || (incidencia.getEstacion2() != null
                    && red.getEstacion(incidencia.getEstacion2().getId()) != incidencia.getEstacion2())) {
                throw new IllegalArgumentException("La incidencia debe usar estaciones registradas en la red");
            }
            validarTramo(incidencia, red);
        }
    }

    public static void guardar(Path fichero, List<Reporte> reportes) throws IOException {
        if (fichero == null) {
            throw new IllegalArgumentException("Falta el fichero de incidencias");
        }
        guardarBytes(fichero, serializar(reportes));
    }

    static byte[] serializar(List<Reporte> reportes) {
        if (reportes == null) {
            throw new IllegalArgumentException("La lista de reportes no puede ser nula ni contener nulos");
        }
        List<String> lineas = new ArrayList<String>();
        lineas.add(CABECERA_COMPLETA);
        for (Reporte reporte : reportes) {
            if (reporte == null) {
                throw new IllegalArgumentException("La lista de reportes contiene un elemento nulo");
            }
            Incidencia i = reporte.getIncidencia();
            List<String> campos = new ArrayList<String>();
            campos.add(i.getTipo().name());
            if (i.getLinea() == null) {
                campos.add("");
            } else {
                campos.add(i.getLinea().name());
            }
            campos.add(i.getEstacion().getId());
            if (i.getEstacion2() == null) {
                campos.add("");
            } else {
                campos.add(i.getEstacion2().getId());
            }
            campos.add(String.valueOf(i.getSegundosExtra()));
            campos.add(i.getDescripcion());
            campos.add(reporte.getEstado().name());
            campos.add(reporte.getAutor());
            campos.add(String.join(SEPARADOR_USUARIOS, reporte.getConfirmaciones()));
            campos.add(String.join(SEPARADOR_USUARIOS, reporte.getContradicciones()));
            campos.add(reporte.getComprobacion().name());
            lineas.add(Csv.escribirFila(campos));
        }
        return (String.join(System.lineSeparator(), lineas) + System.lineSeparator()).getBytes(StandardCharsets.UTF_8);
    }

    static void guardarBytes(Path fichero, byte[] contenido) throws IOException {
        Path destino = fichero.toAbsolutePath().normalize();
        Path carpeta = destino.getParent();
        Files.createDirectories(carpeta);
        Path temporal = Files.createTempFile(carpeta, ".incidencias-", ".tmp");
        try {
            try (java.nio.channels.FileChannel canal = java.nio.channels.FileChannel.open(temporal,
                    java.nio.file.StandardOpenOption.WRITE)) {
                java.nio.ByteBuffer bytes = java.nio.ByteBuffer.wrap(contenido);
                while (bytes.hasRemaining()) {
                    canal.write(bytes);
                }
                canal.force(true);
            }
            // Si el sistema no admite ATOMIC_MOVE, se conserva el archivo anterior y se comunica el error.
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }
}
