package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.datos.CargadorRed;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Linea;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** Comprueba que Estado funciona como clave en HashMap/HashSet (imprescindible para la lista CERRADA). */
class EstadoTest {

    @Test
    void igualdadDeEstados() throws IOException {
        Estacion cuauhtemoc = CargadorRed.cargarDesdeRecursos().getEstacion("cuauhtemoc");

        Estado a = new Estado(cuauhtemoc, Linea.L1);
        Estado b = new Estado(cuauhtemoc, Linea.L1);
        Estado c = new Estado(cuauhtemoc, Linea.L2);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());

        Set<Estado> conjunto = new HashSet<Estado>();
        conjunto.add(a);
        conjunto.add(b);
        assertEquals(1, conjunto.size());

        assertNotEquals(a, c);

        assertEquals("Cuauhtémoc (L1)", a.toString());
    }

    /** Decisión de diseño: la identidad de una estación es su identificador. */
    @Test
    void dosEstacionesConElMismoIdentificadorSonLaMisma() {
        Estacion a = new Estacion("x", "Uno", 25.0, -100.0, false, true, "E");
        Estacion mismoId = new Estacion("x", "Otro nombre", 26.0, -101.0, true, false, "O");
        Estacion otroId = new Estacion("y", "Uno", 25.0, -100.0, false, true, "E");
        assertEquals(a, mismoId);
        assertEquals(a.hashCode(), mismoId.hashCode());
        assertNotEquals(a, otroId);
    }
}
