package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Linea;
import es.upm.ia.metrorrey.modelo.Red;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class CargadorRedTest {

    private static final String SIN_TRANSBORDOS =
            "estacion,linea_a,linea_b,tiempo_segundos,tiempo_movilidad_reducida_segundos,accesible\n";

    private static Red red;

    @BeforeAll
    static void cargar() throws IOException {
        red = CargadorRed.cargarDesdeRecursos();
    }

    @Test
    void recursosExigenLosTresTransbordosDelMapa() throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        for (int i = 0; i < 3; i++) {
            java.util.List<es.upm.ia.metrorrey.modelo.Arista> transbordos = red.getTransbordos();
            transbordos.remove(i);
            Red incompleta = new Red(red.getEstaciones(), red.getTramos(), transbordos);
            org.junit.jupiter.api.Assertions.assertThrows(IOException.class,
                    () -> CargadorRed.validarMetrorrey(incompleta));
        }
    }

    @Test
    void unTransbordoDuplicadoEnCualquierSentidoEsUnError() throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        java.util.List<es.upm.ia.metrorrey.modelo.Arista> transbordos = red.getTransbordos();
        transbordos.add(transbordos.get(0).inversa());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Red(red.getEstaciones(), red.getTramos(), transbordos));
    }

    @Test
    void hay38EstacionesY41Estados() {
        assertEquals(38, red.getEstaciones().size());
        // 19 (L1) + 13 (L2) + 9 (L3) = 41 estados (estación, línea)
        assertEquals(41, red.getNumeroEstados());
        assertEquals(38, red.getTramos().size());
        assertEquals(3, red.getTransbordos().size());
    }

    @Test
    void hayTresEstacionesDeTransbordo() {
        Set<String> ids = new HashSet<String>();
        for (Estacion e : red.getEstaciones()) {
            if (red.esEstacionDeTransbordo(e)) {
                ids.add(e.getId());
            }
        }
        Set<String> esperadas = new HashSet<String>();
        esperadas.add("cuauhtemoc");
        esperadas.add("felix_u_gomez");
        esperadas.add("general_i_zaragoza");
        assertEquals(esperadas, ids);
    }

    @Test
    void extremosDeLasLineas() {
        comprobarExtremos(Linea.L1, "talleres", "exposicion", 19);
        comprobarExtremos(Linea.L2, "sendero", "general_i_zaragoza", 13);
        comprobarExtremos(Linea.L3, "general_i_zaragoza", "hospital_metropolitano", 9);
    }

    private static void comprobarExtremos(Linea linea, String primera, String ultima, int numero) {
        List<Estacion> secuencia = red.getSecuencia(linea);
        assertEquals(numero, secuencia.size());
        assertEquals(primera, secuencia.get(0).getId());
        assertEquals(ultima, secuencia.get(secuencia.size() - 1).getId());
    }

    @Test
    void cuauhtemocL1TieneTresSucesores() {
        // Central (L1), Del Golfo (L1) y el transbordo a Cuauhtémoc (L2)
        Estado cuauhtemocL1 = new Estado(red.getEstacion("cuauhtemoc"), Linea.L1);
        Set<Estado> sucesores = new HashSet<Estado>();
        for (Arista a : red.getSucesores(cuauhtemocL1)) {
            sucesores.add(a.getDestino());
        }
        Set<Estado> esperados = new HashSet<Estado>();
        esperados.add(new Estado(red.getEstacion("central"), Linea.L1));
        esperados.add(new Estado(red.getEstacion("del_golfo"), Linea.L1));
        esperados.add(new Estado(red.getEstacion("cuauhtemoc"), Linea.L2));
        assertEquals(esperados, sucesores);
    }

    @Test
    void velocidadMaximaRazonable() {
        double kmh = red.getVelocidadMaximaMs() * 3.6;
        assertTrue(kmh > 40 && kmh < 120, "v_max = " + kmh + " km/h");
    }

    @Test
    void estacionDesconocidaDaUnErrorClaro() {
        String estaciones = "id,nombre,latitud,longitud,subterranea,accesible,etiqueta\n"
                + "a,A,25.0,-100.0,no,si,E\n"
                + "b,B,25.01,-100.0,no,si,E\n";
        String tramos = "linea,origen,destino,tiempo_segundos\n"
                + "L1,a,zzz,60\n";
        try {
            cargar(estaciones, tramos, SIN_TRANSBORDOS);
            fail("Se esperaba un error por la estación desconocida");
        } catch (IOException e) {
            assertTrue(e.getMessage().contains("zzz"), e.getMessage());
        }
    }

    @Test
    void tramosDesordenadosDanError() {
        String estaciones = "id,nombre,latitud,longitud,subterranea,accesible,etiqueta\n"
                + "a,A,25.0,-100.0,no,si,E\n"
                + "b,B,25.01,-100.0,no,si,E\n"
                + "c,C,25.02,-100.0,no,si,E\n";
        String tramos = "linea,origen,destino,tiempo_segundos\n"
                + "L1,b,c,60\n"
                + "L1,a,b,60\n";
        try {
            cargar(estaciones, tramos, SIN_TRANSBORDOS);
            fail("Se esperaba un error por los tramos desordenados");
        } catch (IOException e) {
            assertTrue(e.getMessage().contains("no están en orden"), e.getMessage());
        }
    }

    // ---------------------------------------------------------------- estaciones no registradas

    /** Estaciones de una red mínima: x en L1 y L2 (transbordo), y en L1, z en L2. */
    private static final Estacion X = new Estacion("x", "X", 25.00, -100.00, false, true, "E");
    private static final Estacion Y = new Estacion("y", "Y", 25.01, -100.00, false, true, "E");
    private static final Estacion Z = new Estacion("z", "Z", 25.00, -100.01, false, true, "E");
    /** Mismo identificador que X, pero es otro objeto con otros datos: no está registrada en la red. */
    private static final Estacion X_FALSA = new Estacion("x", "X falsa", 30.0, -90.0, true, false, "O");

    private static List<Estacion> estacionesRegistradas() {
        List<Estacion> lista = new ArrayList<Estacion>();
        lista.add(X);
        lista.add(Y);
        lista.add(Z);
        return lista;
    }

    private static List<Arista> tramos(Estacion inicioL1) {
        List<Arista> lista = new ArrayList<Arista>();
        lista.add(Arista.crearTramo(new Estado(inicioL1, Linea.L1), new Estado(Y, Linea.L1), 60));
        lista.add(Arista.crearTramo(new Estado(X, Linea.L2), new Estado(Z, Linea.L2), 60));
        return lista;
    }

    private static List<Arista> transbordo(Estacion estacion) {
        List<Arista> lista = new ArrayList<Arista>();
        lista.add(Arista.crearTransbordo(new Estado(estacion, Linea.L1), new Estado(estacion, Linea.L2), 120, 180, true));
        return lista;
    }

    @Test
    void conLasEstacionesRegistradasLaRedSeConstruye() {
        Red r = new Red(estacionesRegistradas(), tramos(X), transbordo(X));
        assertEquals(4, r.getNumeroEstados());
        assertTrue(r.esEstacionDeTransbordo(X));
    }

    @Test
    void seRechazaUnTransbordoConUnaEstacionNoRegistrada() {
        try {
            new Red(estacionesRegistradas(), tramos(X), transbordo(X_FALSA));
            fail("Se esperaba un error por la estación no registrada");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("distinta de la registrada"), e.getMessage());
        }
    }

    @Test
    void seRechazaUnTramoConUnaEstacionNoRegistrada() {
        try {
            new Red(estacionesRegistradas(), tramos(X_FALSA), transbordo(X));
            fail("Se esperaba un error por la estación no registrada");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("distinta de la registrada"), e.getMessage());
        }
    }

    private static Red cargar(String estaciones, String tramos, String transbordos) throws IOException {
        return CargadorRed.cargar(new BufferedReader(new StringReader(estaciones)),
                new BufferedReader(new StringReader(tramos)),
                new BufferedReader(new StringReader(transbordos)));
    }

    @Test
    void coordenadasInvalidasSeRechazanIndicandoLaFila() {
        String[] latitudes = {"NaN", "Infinity", "91", "-91"};
        for (String latitud : latitudes) {
            String estaciones = "id,nombre,latitud,longitud,subterranea,accesible,etiqueta\n"
                    + "a,A," + latitud + ",-100,no,si,E\nb,B,25.01,-100,no,si,E\n";
            try {
                cargar(estaciones, "linea,origen,destino,tiempo_segundos\nL1,a,b,60\n", SIN_TRANSBORDOS);
                fail("No se debe aceptar la latitud " + latitud);
            } catch (IOException error) {
                assertTrue(error.getMessage().contains("Línea 2"), error.getMessage());
            }
        }
    }

    @Test
    void unaRedSinDistanciasPositivasSeRechazaAlCargar() {
        String estaciones = "id,nombre,latitud,longitud,subterranea,accesible,etiqueta\n"
                + "a,A,25,-100,no,si,E\nb,B,25,-100,no,si,E\n";
        try {
            cargar(estaciones, "linea,origen,destino,tiempo_segundos\nL1,a,b,60\n", SIN_TRANSBORDOS);
            fail("v_max cero no permite construir la heurística de tiempo");
        } catch (IOException error) {
            assertTrue(error.getMessage().contains("distancia geográfica positiva"), error.getMessage());
        }
    }
}
