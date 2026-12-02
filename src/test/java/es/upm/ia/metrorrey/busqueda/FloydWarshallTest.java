package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.clima.CondicionClima;
import es.upm.ia.metrorrey.datos.CargadorRed;
import es.upm.ia.metrorrey.incidencias.Incidencia;
import es.upm.ia.metrorrey.incidencias.TipoIncidencia;
import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Linea;
import es.upm.ia.metrorrey.modelo.Red;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Contrastamos A* con Floyd-Warshall sobre el mismo grafo y función de coste. */
class FloydWarshallTest {

    @Test
    void todasLasParejasCoincidenConFloydWarshallEnCuatroContextos() throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        List<Estado> estados = new ArrayList<Estado>();
        for (Estacion estacion : red.getEstaciones()) {
            estados.addAll(red.getEstados(estacion));
        }
        Map<Estado, Integer> indice = new HashMap<Estado, Integer>();
        for (int i = 0; i < estados.size(); i++) {
            indice.put(estados.get(i), i);
        }
        AEstrella buscador = new AEstrella(red);
        Heuristica heuristica = new HeuristicaTiempoMinimo(red.getVelocidadMaximaMs());
        int comprobaciones = 0;
        for (Contexto contexto : contextos(red)) {
            FuncionCoste funcionCoste = new FuncionCoste(contexto);
            double[][] distancias = distancias(estados, indice, red, funcionCoste);
            String condiciones = contexto.getClima() + ", movilidad reducida: " + contexto.hayMovilidadReducida()
                    + ", penalización: " + contexto.getPenalizacionTransbordoSegundos() + " s"
                    + ", incidencias: " + contexto.getIncidencias();
            for (Estacion origen : red.getEstaciones()) {
                for (Estacion destino : red.getEstaciones()) {
                    double esperado = costeEsperado(origen, destino, red, funcionCoste, distancias, indice);
                    ResultadoBusqueda resultado = buscador.buscar(origen, destino, contexto, heuristica);
                    String caso = origen + " -> " + destino + " / " + condiciones;
                    assertEquals(Double.isFinite(esperado), resultado.hayRuta(), caso);
                    if (resultado.hayRuta()) {
                        assertEquals(esperado, resultado.getCoste(), 1e-7, caso);
                        comprobarCamino(origen, destino, resultado, red, funcionCoste, caso);
                    }
                    comprobaciones++;
                }
            }
        }
        assertEquals(5776, comprobaciones);
    }

    private static List<Contexto> contextos(Red red) {
        List<Contexto> contextos = new ArrayList<Contexto>();
        contextos.add(Contexto.porDefecto());
        contextos.add(new Contexto(true, CondicionClima.LLUVIA, new ArrayList<Incidencia>(), 0));
        List<Incidencia> incidencias = new ArrayList<Incidencia>();
        incidencias.add(Incidencia.enEstacion(TipoIncidencia.ESTACION_CERRADA, red.getEstacion("del_golfo"), 0, ""));
        contextos.add(new Contexto(false, CondicionClima.TORMENTA, incidencias, 300));
        incidencias = new ArrayList<Incidencia>();
        Estado talleres = new Estado(red.getEstacion("talleres"), Linea.L1);
        Estado sanBernabe = new Estado(red.getEstacion("san_bernabe"), Linea.L1);
        Arista tramoCortado = red.getSucesores(talleres).stream()
                .filter(arista -> arista.getDestino().equals(sanBernabe))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Falta el tramo L1 Talleres–San Bernabé"));
        incidencias.add(Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, tramoCortado, 0, ""));
        incidencias.add(Incidencia.enEstacion(TipoIncidencia.ASCENSOR_AVERIADO, red.getEstacion("general_i_zaragoza"), 0, ""));
        contextos.add(new Contexto(true, CondicionClima.CALOR_EXTREMO, incidencias, 120));
        return contextos;
    }

    private static double[][] distancias(List<Estado> estados, Map<Estado, Integer> indice, Red red,
                                         FuncionCoste funcionCoste) {
        int numero = estados.size();
        double[][] distancias = new double[numero][numero];
        for (int i = 0; i < numero; i++) {
            for (int j = 0; j < numero; j++) {
                distancias[i][j] = Double.POSITIVE_INFINITY;
            }
            distancias[i][i] = 0;
            for (Arista arista : red.getSucesores(estados.get(i))) {
                CosteArista coste = funcionCoste.coste(arista);
                if (!coste.esBloqueada()) {
                    int j = indice.get(arista.getDestino());
                    distancias[i][j] = Math.min(distancias[i][j], coste.getTotal());
                }
            }
        }
        for (int k = 0; k < numero; k++) {
            for (int i = 0; i < numero; i++) {
                for (int j = 0; j < numero; j++) {
                    distancias[i][j] = Math.min(distancias[i][j], distancias[i][k] + distancias[k][j]);
                }
            }
        }
        return distancias;
    }

    private static double costeEsperado(Estacion origen, Estacion destino, Red red, FuncionCoste funcionCoste,
                                        double[][] distancias, Map<Estado, Integer> indice) {
        double minimo = Double.POSITIVE_INFINITY;
        if (funcionCoste.esUtilizable(origen) && funcionCoste.esUtilizable(destino)) {
            for (Estado inicial : red.getEstados(origen)) {
                for (Estado meta : red.getEstados(destino)) {
                    minimo = Math.min(minimo, distancias[indice.get(inicial)][indice.get(meta)]);
                }
            }
        }
        return minimo;
    }

    private static void comprobarCamino(Estacion origen, Estacion destino, ResultadoBusqueda resultado,
                                         Red red, FuncionCoste funcionCoste, String caso) {
        List<NodoBusqueda> camino = resultado.getCamino();
        assertFalse(camino.isEmpty(), caso);
        assertEquals(origen, camino.get(0).getEstado().getEstacion(), caso);
        assertEquals(destino, camino.get(camino.size() - 1).getEstado().getEstacion(), caso);
        double suma = 0;
        for (int i = 1; i < camino.size(); i++) {
            NodoBusqueda nodo = camino.get(i);
            Estado estadoAnterior = camino.get(i - 1).getEstado();
            Arista arista = nodo.getArista();
            assertNotNull(arista, caso);
            assertTrue(red.getSucesores(estadoAnterior).contains(arista), caso);
            assertEquals(estadoAnterior, arista.getOrigen(), caso);
            assertEquals(nodo.getEstado(), arista.getDestino(), caso);
            CosteArista coste = funcionCoste.coste(arista);
            assertFalse(coste.esBloqueada(), caso);
            suma = suma + coste.getTotal();
            assertEquals(suma, nodo.getG(), 1e-7, caso);
        }
        assertEquals(resultado.getCoste(), suma, 1e-7, caso);
    }
}
