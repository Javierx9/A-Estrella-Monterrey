package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.clima.CondicionClima;
import es.upm.ia.metrorrey.modelo.*;
import es.upm.ia.metrorrey.incidencias.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SugerenciasTest {
    private Estacion estacion(String id, double longitud, boolean accesible) {
        return new Estacion(id, id, 25, longitud, false, accesible, "E");
    }

    @Test
    void descartaLaEstacionMasCercanaSiEstaDesconectadaDelDestino() {
        Estacion a = estacion("a", -100, true);
        Estacion b = estacion("b", -100.001, true);
        Estacion c = estacion("c", -100.02, true);
        Estacion d = estacion("d", -100.03, true);
        Arista ab = Arista.crearTramo(new Estado(a, Linea.L1), new Estado(b, Linea.L1), 60);
        Arista cd = Arista.crearTramo(new Estado(c, Linea.L2), new Estado(d, Linea.L2), 60);
        Red red = new Red(List.of(a,b,c,d), List.of(ab,cd), List.of());
        Contexto contexto = new Contexto(false, CondicionClima.DESPEJADO,
                List.of(Incidencia.enEstacion(TipoIncidencia.ESTACION_CERRADA, a, 0, "")), 0);
        ResultadoBusqueda r = new AEstrella(red).buscar(a,d,contexto,new HeuristicaNula());
        assertFalse(r.hayRuta());
        assertSame(c, r.getSugerenciaOrigen());
        assertTrue(new AEstrella(red).buscar(r.getSugerenciaOrigen(),d,contexto,new HeuristicaNula()).hayRuta());
    }

    @Test
    void ambosExtremosInutilizablesProponenUnParConectado() {
        Estacion a = estacion("a", -100, false);
        Estacion b = estacion("b", -100.001, true);
        Estacion c = estacion("c", -100.02, true);
        Estacion d = estacion("d", -100.03, false);
        Red red = new Red(List.of(a,b,c,d), List.of(
                Arista.crearTramo(new Estado(a,Linea.L1),new Estado(b,Linea.L1),60),
                Arista.crearTramo(new Estado(c,Linea.L2),new Estado(d,Linea.L2),60)), List.of());
        Contexto contexto = new Contexto(true,CondicionClima.DESPEJADO,List.of(),0);
        ResultadoBusqueda r = new AEstrella(red).buscar(a,d,contexto,new HeuristicaNula());
        assertNotNull(r.getSugerenciaOrigen());
        assertNotNull(r.getSugerenciaDestino());
        assertTrue(new AEstrella(red).buscar(r.getSugerenciaOrigen(),r.getSugerenciaDestino(),contexto,new HeuristicaNula()).hayRuta());
    }

    @Test
    void accesoDesdeLaCalleYTransbordoInternoSonAtributosIndependientes() {
        Estacion a = estacion("a", -100, true);
        Estacion b = estacion("b", -100.01, false);
        Estacion c = estacion("c", -100.02, true);
        Arista cambio = Arista.crearTransbordo(new Estado(b,Linea.L1),new Estado(b,Linea.L2),60,90,true);
        Red red = new Red(List.of(a,b,c),List.of(
                Arista.crearTramo(new Estado(a,Linea.L1),new Estado(b,Linea.L1),60),
                Arista.crearTramo(new Estado(b,Linea.L2),new Estado(c,Linea.L2),60)),List.of(cambio));
        Contexto contexto = new Contexto(true,CondicionClima.DESPEJADO,List.of(),0);
        assertFalse(new FuncionCoste(contexto).esUtilizable(b));
        assertTrue(new AEstrella(red).buscar(a,c,contexto,new HeuristicaNula()).hayRuta());
    }
}
