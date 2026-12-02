package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Linea;
import es.upm.ia.metrorrey.modelo.Red;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public final class CargadorRed {

    public static final String RUTA_ESTACIONES = "/datos/estaciones.csv";
    public static final String RUTA_TRAMOS = "/datos/tramos.csv";
    public static final String RUTA_TRANSBORDOS = "/datos/transbordos.csv";

    private CargadorRed() {
    }

	/** Carga la red desde los CSV del proyecto.
     * Con try, Java cierra los ficheros que se hayan llegado a abrir
     * aunque falle la apertura de otro o la lectura.
     */
    public static Red cargarDesdeRecursos() throws IOException {
        try (BufferedReader estaciones = abrir(RUTA_ESTACIONES);
             BufferedReader tramos = abrir(RUTA_TRAMOS);
             BufferedReader transbordos = abrir(RUTA_TRANSBORDOS)) {
            Red red = cargar(estaciones, tramos, transbordos);
            validarMetrorrey(red);
            return red;
        }
    }

    // Comprobamos que los recursos contienen el mapa completo que pide la práctica.

    static void validarMetrorrey(Red red) throws IOException {
        if (red.getEstaciones().size() != 38 || red.getNumeroEstados() != 41
                || red.getSecuencia(Linea.L1).size() != 19 || red.getSecuencia(Linea.L2).size() != 13
                || red.getSecuencia(Linea.L3).size() != 9 || red.getTransbordos().size() != 3) {
            throw new IOException("La red de Metrorrey debe tener 38 estaciones, líneas de 19/13/9 y tres transbordos");
        }
        exigirTransbordo(red, "cuauhtemoc", Linea.L1, Linea.L2);
        exigirTransbordo(red, "felix_u_gomez", Linea.L1, Linea.L3);
        exigirTransbordo(red, "general_i_zaragoza", Linea.L2, Linea.L3);
    }

    // Además del número total, verificamos que estén los tres transbordos concretos.
    private static void exigirTransbordo(Red red, String id, Linea a, Linea b) throws IOException {
        boolean encontrado = false;
        for (Arista arista : red.getTransbordos()) {
            if (arista.getOrigen().getEstacion().getId().equals(id)
                    && ((arista.getOrigen().getLinea() == a && arista.getDestino().getLinea() == b)
                    || (arista.getOrigen().getLinea() == b && arista.getDestino().getLinea() == a))) {
                encontrado = true;
            }
        }
        if (!encontrado) {
            throw new IOException("Falta el transbordo de Metrorrey " + id + " (" + a + "/" + b + ")");
        }
    }

    // Los CSV se leen desde resources usando UTF-8.
    private static BufferedReader abrir(String ruta) throws IOException {
        InputStream entrada = CargadorRed.class.getResourceAsStream(ruta);
        if (entrada == null) {
            throw new FileNotFoundException("No se encuentra el fichero de datos " + ruta);
        }
        return new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8));
    }

    // Primero se leen las estaciones para poder resolver después los ids de los tramos.

    public static Red cargar(BufferedReader estaciones, BufferedReader tramos, BufferedReader transbordos)
            throws IOException {
        try {
            Map<String, Estacion> porId = new HashMap<String, Estacion>();
            List<Estacion> listaEstaciones = leerEstaciones(estaciones, porId);
            List<Arista> listaTramos = leerTramos(tramos, porId);
            List<Arista> listaTransbordos = leerTransbordos(transbordos, porId);
            return new Red(listaEstaciones, listaTramos, listaTransbordos);
        } catch (IllegalArgumentException e) {
            throw new IOException("Datos de la red no válidos: " + e.getMessage(), e);
        }
    }

    // Guardamos las estaciones en una lista y también en un mapa para encontrarlas por id.
    private static List<Estacion> leerEstaciones(BufferedReader lector, Map<String, Estacion> porId) throws IOException {
        List<Estacion> lista = new ArrayList<Estacion>();
        for (Csv.Fila f : Csv.leer(lector)) {
            Estacion e = leerEstacion(f);
            if (porId.containsKey(e.getId())) {
                throw new IllegalArgumentException("Línea " + f.getNumeroLinea() + ": id de estación repetido '" + e.getId() + "'");
            }
            porId.put(e.getId(), e);
            lista.add(e);
        }
        return lista;
    }

    private static Estacion leerEstacion(Csv.Fila fila) {
        Estacion estacion;
        try {
            estacion = new Estacion(fila.get("id"), fila.get("nombre"),
                    fila.decimal("latitud"), fila.decimal("longitud"),
                    fila.booleano("subterranea"), fila.booleano("accesible"), fila.opcional("etiqueta"));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Línea " + fila.getNumeroLinea() + ": " + e.getMessage(), e);
        }
        return estacion;
    }

    // Cada tramo conecta dos estaciones de la misma línea.
    private static List<Arista> leerTramos(BufferedReader lector, Map<String, Estacion> porId) throws IOException {
        List<Arista> lista = new ArrayList<Arista>();
        for (Csv.Fila f : Csv.leer(lector)) {
            Linea linea = linea(f, "linea");
            Estacion origen = estacion(porId, f, "origen");
            Estacion destino = estacion(porId, f, "destino");
            try {
                lista.add(Arista.crearTramo(new Estado(origen, linea), new Estado(destino, linea), f.entero("tiempo_segundos")));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Línea " + f.getNumeroLinea() + ": " + e.getMessage(), e);
            }
        }
        return lista;
    }

    // Los transbordos unen dos estados de una misma estación, pero de líneas distintas.
    private static List<Arista> leerTransbordos(BufferedReader lector, Map<String, Estacion> porId) throws IOException {
        List<Arista> lista = new ArrayList<Arista>();
        for (Csv.Fila f : Csv.leer(lector)) {
            Estacion e = estacion(porId, f, "estacion");
            try {
                lista.add(Arista.crearTransbordo(
                    new Estado(e, linea(f, "linea_a")), new Estado(e, linea(f, "linea_b")),
                    f.entero("tiempo_segundos"), f.entero("tiempo_movilidad_reducida_segundos"),
                    f.booleano("accesible")));
            } catch (IllegalArgumentException error) {
                throw new IllegalArgumentException("Línea " + f.getNumeroLinea() + ": " + error.getMessage(), error);
            }
        }
        return lista;
    }

    private static Linea linea(Csv.Fila f, String columna) {
        try {
            return Linea.desdeTexto(f.get(columna));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Línea " + f.getNumeroLinea() + ": " + e.getMessage());
        }
    }

    private static Estacion estacion(Map<String, Estacion> porId, Csv.Fila f, String columna) {
        String id = f.get(columna);
        Estacion e = porId.get(id);
        if (e == null) {
            throw new IllegalArgumentException("Línea " + f.getNumeroLinea() + ": estación desconocida '" + id + "'");
        }
        return e;
    }
}
