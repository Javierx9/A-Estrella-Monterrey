package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Geo;
import es.upm.ia.metrorrey.modelo.Linea;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ValidacionNumericaTest {

    @Test
    void laVelocidadDebeSerFinitaYPositiva() {
        double[] velocidades = {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double velocidad : velocidades) {
            try {
                new HeuristicaTiempoMinimo(velocidad);
                fail("No debe aceptarse la velocidad " + velocidad);
            } catch (IllegalArgumentException error) {
                assertTrue(error.getMessage().contains("velocidad"), error.getMessage());
            }
        }
    }

    @Test
    void coordenadasFueraDelDominioNoLleganALaDistancia() {
        double[][] coordenadas = {{91, 0}, {-91, 0}, {0, 181}, {0, -181}, {Double.NaN, 0}, {0, Double.POSITIVE_INFINITY}};
        for (double[] coordenada : coordenadas) {
            try {
                new Estacion("x", "X", coordenada[0], coordenada[1], false, true, "E");
                fail("La estación no debe aceptar estas coordenadas");
            } catch (IllegalArgumentException error) {
                assertTrue(error.getMessage().contains("latitud") || error.getMessage().contains("longitud"));
            }
        }
        assertEquals(0, Geo.distanciaMetros(90, 180, 90, 180), 1e-9);
    }

    @Test
    void losComponentesDelCosteDebenSerFinitosYNoNegativos() {
        double[] valoresInvalidos = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double valor : valoresInvalidos) {
            assertThrows(IllegalArgumentException.class,
                    () -> CosteArista.conTiempos(valor, 0, 0, 0), "Base " + valor);
            IllegalArgumentException errorClima = assertThrows(IllegalArgumentException.class,
                    () -> CosteArista.conTiempos(60, valor, 0, 0), "Clima " + valor);
            assertTrue(errorClima.getMessage().contains("clima"), errorClima.getMessage());
            assertThrows(IllegalArgumentException.class,
                    () -> CosteArista.conTiempos(60, 0, valor, 0), "Incidencias " + valor);
            assertThrows(IllegalArgumentException.class,
                    () -> CosteArista.conTiempos(60, 0, 0, valor), "Penalización " + valor);
        }

        assertEquals(0, CosteArista.conTiempos(0, 0, 0, 0).getTotal(), 1e-9);
        assertEquals(60, CosteArista.conTiempos(60, 0, 0, 0).getTotal(), 1e-9);
    }

    @Test
    void elTiempoDeUnTramoDebeSerPositivo() {
        Estado origen = new Estado(new Estacion("a", "A", 25, -100, false, true, "E"), Linea.L1);
        Estado destino = new Estado(new Estacion("b", "B", 25, -100.01, false, true, "E"), Linea.L1);

        assertThrows(IllegalArgumentException.class, () -> Arista.crearTramo(origen, destino, 0));
        assertThrows(IllegalArgumentException.class, () -> Arista.crearTramo(origen, destino, -1));
    }
}
