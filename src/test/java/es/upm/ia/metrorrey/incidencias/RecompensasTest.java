package es.upm.ia.metrorrey.incidencias;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Comprueba que los puntos y los canjes coinciden con las reglas del sistema de recompensas. */
class RecompensasTest {

    @Test
    void puntosDeCadaAccion() {
        assertEquals(10, AccionRecompensa.REPORTE_CONFIRMADO.getPuntos());
        assertEquals(5, AccionRecompensa.CONFIRMAR_QUE_SIGUE.getPuntos());
        assertEquals(3, AccionRecompensa.ARREGLADA_GRACIAS_AL_REPORTE.getPuntos());
        assertEquals(-15, AccionRecompensa.REPORTE_FALSO.getPuntos());
        assertEquals(4, AccionRecompensa.values().length);
    }

    @Test
    void puntosConSigno() {
        assertEquals("+10", AccionRecompensa.REPORTE_CONFIRMADO.getPuntosConSigno());
        assertEquals("−15", AccionRecompensa.REPORTE_FALSO.getPuntosConSigno());
    }

    @Test
    void todasLasAccionesExplicanCuandoSeAplican() {
        for (AccionRecompensa a : AccionRecompensa.values()) {
            assertFalse(a.getAccion().isBlank(), a.name());
            assertFalse(a.getCondicion().isBlank(), a.name());
        }
    }

    @Test
    void puntosDeCadaCanje() {
        assertEquals(200, CanjePuntos.BONO_10_VIAJES.getPuntos());
        assertEquals(350, CanjePuntos.BONO_1_MES.getPuntos());
        assertEquals(2, CanjePuntos.values().length);
    }
}
