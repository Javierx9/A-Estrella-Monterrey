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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class AEstrellaTest {

    private static final double EPS = 1e-6;

    private static Red red;
    private static AEstrella aEstrella;
    private static Heuristica heuristica;
    private static Heuristica nula;

    @BeforeAll
    static void preparar() throws IOException {
        red = CargadorRed.cargarDesdeRecursos();
        aEstrella = new AEstrella(red);
        heuristica = new HeuristicaTiempoMinimo(red.getVelocidadMaximaMs());
        nula = new HeuristicaNula();
    }

    private static Estacion e(String id) {
        return red.getEstacion(id);
    }

    /** Búsqueda lineal del tramo de esa línea entre a y b (en cualquier sentido). */
    private static Arista tramo(Linea linea, String a, String b) {
        List<Arista> tramos = red.getTramos();
        Arista encontrado = null;
        int i = 0;
        while (i < tramos.size() && encontrado == null) {
            Arista t = tramos.get(i);
            String origen = t.getOrigen().getEstacion().getId();
            String destino = t.getDestino().getEstacion().getId();
            if (t.getOrigen().getLinea() == linea
                    && ((origen.equals(a) && destino.equals(b)) || (origen.equals(b) && destino.equals(a)))) {
                encontrado = t;
            }
            i++;
        }
        if (encontrado == null) {
            throw new IllegalArgumentException("No existe el tramo " + a + " - " + b);
        }
        return encontrado;
    }

    private static Contexto contexto(boolean movilidadReducida, CondicionClima clima, int penalizacion, Incidencia... incidencias) {
        List<Incidencia> lista = new ArrayList<Incidencia>();
        for (Incidencia i : incidencias) {
            lista.add(i);
        }
        return new Contexto(movilidadReducida, clima, lista, penalizacion);
    }

    private static ResultadoBusqueda buscar(String origen, String destino, Contexto contexto) {
        return aEstrella.buscar(e(origen), e(destino), contexto, heuristica);
    }

    /** Estaciones donde se hace transbordo, en orden. */
    private static List<String> transbordos(ResultadoBusqueda r) {
        List<String> estaciones = new ArrayList<String>();
        for (NodoBusqueda n : r.getPasos()) {
            if (n.getArista().esTransbordo()) {
                estaciones.add(n.getEstado().getEstacion().getId());
            }
        }
        return estaciones;
    }

    private static List<String> lista(String... ids) {
        List<String> lista = new ArrayList<String>();
        for (String id : ids) {
            lista.add(id);
        }
        return lista;
    }

    @Test
    void alamedaMetalurgicosVaPorZaragoza() {
        // Por Zaragoza: 60+60+120 (L2) + 180 (transbordo) + 120+60+120+120 (L3) = 840 s, 1 transbordo
        // Por Cuauhtémoc y Félix: 120 + 240 + 240 + 180 + 120 = 900 s, 2 transbordos
        ResultadoBusqueda r = buscar("alameda", "metalurgicos", Contexto.porDefecto());
        assertTrue(r.hayRuta());
        assertEquals(840, r.getCoste(), EPS);
        assertEquals(lista("general_i_zaragoza"), transbordos(r));
    }

    @Test
    void mitrasRegina() {
        // 5 tramos L1 (600) + transbordo Cuauhtémoc (240) + 120 + 60 (L2) = 1020 s
        ResultadoBusqueda r = buscar("mitras", "regina", Contexto.porDefecto());
        assertEquals(1020, r.getCoste(), EPS);
        assertEquals(lista("cuauhtemoc"), transbordos(r));
    }

    @Test
    void mismaEstacion() {
        ResultadoBusqueda r = buscar("cuauhtemoc", "cuauhtemoc", Contexto.porDefecto());
        assertTrue(r.hayRuta());
        assertEquals(0, r.getCoste(), EPS);
        assertTrue(r.getPasos().isEmpty());
        assertEquals(1, r.getCamino().size());
        assertEquals(e("cuauhtemoc"), r.getCamino().get(0).getEstado().getEstacion());
        assertEquals(0, r.getNodosExpandidos());
        assertEquals(1, r.getNodosProcesados());
    }

    @Test
    void trazaTerminaAlExtraerLaMeta() {
        ResultadoBusqueda r = buscar("talleres", "exposicion", Contexto.porDefecto());
        List<PasoTraza> traza = r.getTraza();
        PasoTraza ultimo = traza.get(traza.size() - 1);
        assertTrue(ultimo.esMeta());
        assertEquals(e("exposicion"), ultimo.getEstado().getEstacion());
        assertEquals(r.getNodosProcesados(), traza.size());
        assertEquals(r.getNodosExpandidos() + 1, traza.size());
        assertEquals(0, ultimo.getNuevosSucesores()); // la meta no se expande

        // Contamos los nodos iniciales y los añadidos en cada expansión.
        int sumaNuevos = 0;
        for (PasoTraza paso : traza) {
            sumaNuevos = sumaNuevos + paso.getNuevosSucesores();
        }
        assertEquals(red.getEstados(e("talleres")).size() + sumaNuevos, r.getNodosGenerados());

        // Comprobamos que CERRADA sigue el orden de extracción e incluye la meta.
        List<Estado> cerrada = r.getCerrada();
        assertEquals(traza.size(), cerrada.size());
        assertEquals(e("talleres"), cerrada.get(0).getEstacion());
        for (int i = 0; i < traza.size(); i++) {
            assertEquals(traza.get(i).getEstado(), cerrada.get(i));
        }
    }

    @Test
    void elMotivoDeUnTramoCortadoIndicaDonde() {
        Arista tramoCortado = tramo(Linea.L1, "talleres", "san_bernabe");
        Incidencia corte = Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, tramoCortado, 0, "");
        FuncionCoste funcionCoste = new FuncionCoste(contexto(false, CondicionClima.DESPEJADO, 0, corte));
        CosteArista coste = funcionCoste.coste(tramoCortado);
        assertTrue(coste.esBloqueada());

        String motivo = coste.getMotivoBloqueo();
        assertTrue(motivo.startsWith("Tramo cortado"), motivo);
        assertTrue(motivo.matches(".*\\bL1\\b.*"), motivo);
        assertTrue(motivo.contains("Talleres"), motivo);
        assertTrue(motivo.contains("San Bernabé"), motivo);
    }

    /** Contextos variados para comprobar que la heurística sigue siendo válida con todos los extras. */
    private static List<Contexto> contextosDePrueba() {
        List<Contexto> contextos = new ArrayList<Contexto>();
        contextos.add(Contexto.porDefecto());
        contextos.add(contexto(true, CondicionClima.LLUVIA, 0));
        contextos.add(contexto(false, CondicionClima.TORMENTA, 300,
                Incidencia.enTramo(TipoIncidencia.RETRASO_TRAMO, tramo(Linea.L1, "del_golfo", "felix_u_gomez"), 300, ""),
                Incidencia.enEstacion(TipoIncidencia.ESCALERA_AVERIADA, e("cuauhtemoc"), 90, "")));
        contextos.add(contexto(true, CondicionClima.CALOR_EXTREMO, 120,
                Incidencia.enEstacion(TipoIncidencia.ASCENSOR_AVERIADO, e("general_i_zaragoza"), 0, ""),
                Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, tramo(Linea.L3, "colonia_moderna", "ruiz_cortines"), 0, "")));
        return contextos;
    }

    @Test
    void aEstrellaDaElMismoCosteQueCosteUniformeEnTodasLasParejas() {
        int expandidosAEstrella = 0;
        int expandidosUniforme = 0;
        for (Contexto c : contextosDePrueba()) {
            for (Estacion o : red.getEstaciones()) {
                for (Estacion d : red.getEstaciones()) {
                    ResultadoBusqueda conH = aEstrella.buscar(o, d, c, heuristica);
                    ResultadoBusqueda sinH = aEstrella.buscar(o, d, c, nula);
                    assertEquals(sinH.hayRuta(), conH.hayRuta(), o + " -> " + d);
                    if (conH.hayRuta()) {
                        assertEquals(sinH.getCoste(), conH.getCoste(), EPS, o + " -> " + d);
                    }
                    expandidosAEstrella = expandidosAEstrella + conH.getNodosExpandidos();
                    expandidosUniforme = expandidosUniforme + sinH.getNodosExpandidos();
                }
            }
        }
        assertTrue(expandidosAEstrella < expandidosUniforme,
                "Expansiones totales en los contextos probados. A*: " + expandidosAEstrella + " frente a " + expandidosUniforme);
    }

    @Test
    void heuristicaConsistenteEnTodasLasAristas() {
        for (Contexto c : contextosDePrueba()) {
            FuncionCoste funcionCoste = new FuncionCoste(c);
            for (Estacion meta : red.getEstaciones()) {
                for (Estacion estacion : red.getEstaciones()) {
                    for (Estado n : red.getEstados(estacion)) {
                        for (Arista a : red.getSucesores(n)) {
                            CosteArista coste = funcionCoste.coste(a);
                            if (!coste.esBloqueada()) {
                                double hn = heuristica.estimar(n, meta);
                                double hm = heuristica.estimar(a.getDestino(), meta);
                                assertTrue(hn <= coste.getTotal() + hm + EPS,
                                        "h no es consistente en " + a + " hacia " + meta);
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void heuristicaFinitaNoNegativaYCeroEnTodosLosEstadosMeta() {
        for (Estacion meta : red.getEstaciones()) {
            for (Estacion estacion : red.getEstaciones()) {
                for (Estado estado : red.getEstados(estacion)) {
                    double estimacion = heuristica.estimar(estado, meta);
                    String caso = estado + " hacia " + meta;
                    assertTrue(Double.isFinite(estimacion), caso);
                    assertTrue(estimacion >= 0, caso);
                    if (estacion.equals(meta)) {
                        assertEquals(0, estimacion, caso);
                    }
                }
            }
        }

        Estado regina = new Estado(e("regina"), Linea.L2);
        assertTrue(heuristica.estimar(regina, e("exposicion")) > 0);
    }

    @Test
    void penalizacionPorTransbordoCambiaLaRuta() {
        // Regina -> Ruiz Cortines
        // Por Cuauhtémoc y Félix: 180 + 240 + 240 + 180 + 300 = 1140 s, 2 transbordos
        // Por Zaragoza:           180 + 360 + 180 + 300 + 300 = 1320 s, 1 transbordo
        // Con penalización P: 1140 + 2P frente a 1320 + P, cambia si P > 180 s
        ResultadoBusqueda sinPenalizacion = buscar("regina", "ruiz_cortines", Contexto.porDefecto());
        assertEquals(lista("cuauhtemoc", "felix_u_gomez"), transbordos(sinPenalizacion));
        assertEquals(1140, sinPenalizacion.getCoste(), EPS);

        // Con esta penalización, las dos rutas tienen el mismo coste.
        ResultadoBusqueda empate = buscar("regina", "ruiz_cortines",
                contexto(false, CondicionClima.DESPEJADO, 180));
        assertTrue(empate.hayRuta());
        assertEquals(1500, empate.getCoste(), EPS);

        ResultadoBusqueda conPenalizacion = buscar("regina", "ruiz_cortines", contexto(false, CondicionClima.DESPEJADO, 240));
        assertEquals(lista("general_i_zaragoza"), transbordos(conPenalizacion));
        assertEquals(1320, conPenalizacion.getTiempoReal(), EPS);
        assertEquals(1320 + 240, conPenalizacion.getCoste(), EPS);
    }

    @Test
    void lluviaSoloAfectaALosTramosEnSuperficie() {
        Contexto lluvia = contexto(false, CondicionClima.LLUVIA, 0);
        assertEquals(132, buscar("mitras", "simon_bolivar", lluvia).getCoste(), EPS); // 120 * 1,10
        assertEquals(60, buscar("alameda", "fundadores", lluvia).getCoste(), EPS);    // subterráneo
    }

    @Test
    void lluviaYRetrasoSumanTiempoYLaPenalizacionSoloAumentaElCoste() {
        Arista tramoAfectado = tramo(Linea.L3, "felix_u_gomez", "metalurgicos");
        Incidencia retraso = Incidencia.enTramo(TipoIncidencia.RETRASO_TRAMO, tramoAfectado, 120, "");

        for (int penalizacion : new int[]{0, 120}) {
            Contexto contextoViaje = contexto(false, CondicionClima.LLUVIA, penalizacion, retraso);
            ResultadoBusqueda resultado = buscar("del_golfo", "metalurgicos", contextoViaje);
            String caso = "Penalización de " + penalizacion + " s";

            assertTrue(resultado.hayRuta(), caso);
            assertEquals(lista("felix_u_gomez"), transbordos(resultado), caso);

            List<NodoBusqueda> pasos = resultado.getPasos();
            assertEquals(3, pasos.size(), caso);

            // Sumamos 12 s de lluvia en cada tramo y 60 s en el transbordo.
            assertEquals(132, pasos.get(0).getCoste().getTiempoReal(), EPS, caso);
            assertEquals(240, pasos.get(1).getCoste().getTiempoReal(), EPS, caso);
            assertEquals(252, pasos.get(2).getCoste().getTiempoReal(), EPS, caso);
            assertEquals(624, resultado.getTiempoReal(), EPS, caso);
            assertEquals(penalizacion == 0 ? 624 : 744, resultado.getCoste(), EPS, caso);
        }
    }

    @Test
    void tramoCortadoEnElTrianguloCambiaLaRuta() {
        Incidencia corte = Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, tramo(Linea.L2, "padre_mier", "general_i_zaragoza"), 0, "");
        ResultadoBusqueda r = buscar("alameda", "metalurgicos", contexto(false, CondicionClima.DESPEJADO, 0, corte));
        assertEquals(lista("cuauhtemoc", "felix_u_gomez"), transbordos(r));
        assertEquals(900, r.getCoste(), EPS);

        // Sin la incidencia se vuelve a la ruta original
        assertEquals(840, buscar("alameda", "metalurgicos", Contexto.porDefecto()).getCoste(), EPS);
    }

    @Test
    void tramoCortadoFueraDelTrianguloDejaSinRuta() {
        Incidencia corte = Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, tramo(Linea.L1, "talleres", "san_bernabe"), 0, "");
        ResultadoBusqueda resultado = buscar("talleres", "exposicion",
                contexto(false, CondicionClima.DESPEJADO, 0, corte));
        assertFalse(resultado.hayRuta());
        assertTrue(resultado.getCamino().isEmpty());
        assertTrue(resultado.getMensaje().startsWith("No existe ninguna ruta"), resultado.getMensaje());
        assertEquals(1, resultado.getNodosExpandidos()); // ABIERTA se vacía al expandir Talleres.
    }

    @Test
    void retrasoFueraDelTrianguloMantieneLaRutaYSumaTiempo() {
        Incidencia retraso = Incidencia.enTramo(TipoIncidencia.RETRASO_TRAMO, tramo(Linea.L1, "mitras", "simon_bolivar"), 300, "");
        ResultadoBusqueda r = buscar("mitras", "regina", contexto(false, CondicionClima.DESPEJADO, 0, retraso));
        assertEquals(lista("cuauhtemoc"), transbordos(r));
        assertEquals(1020 + 300, r.getCoste(), EPS);
    }

    @Test
    void estacionCerradaSeAtraviesaSinParar() {
        Incidencia cierre = Incidencia.enEstacion(TipoIncidencia.ESTACION_CERRADA, e("del_golfo"), 0, "");
        Contexto c = contexto(false, CondicionClima.DESPEJADO, 0, cierre);
        ResultadoBusqueda r = buscar("cuauhtemoc", "felix_u_gomez", c);
        assertTrue(r.hayRuta());
        assertEquals(240, r.getCoste(), EPS);

        Itinerario itinerario = Itinerario.construir(r, red, c);
        assertEquals(1, itinerario.getParadas());
        PasoItinerario viaje = itinerario.getPasos().get(0);
        boolean avisa = false;
        for (String aviso : viaje.getAvisos()) {
            if (aviso.contains("pasa sin parar por Del Golfo")) {
                avisa = true;
            }
        }
        assertTrue(avisa, "Debería avisar de que el tren pasa sin parar por Del Golfo");
    }

    @Test
    void seRechazanOrigenesNulosODesconocidosConUnMensajeClaro() {
        Estacion[] origenes = {null, new Estacion("ajena", "Ajena", 25, -100, false, true, "E")};
        for (Estacion origen : origenes) {
            try {
                aEstrella.buscar(origen, e("regina"), Contexto.porDefecto(), heuristica);
                fail("No se debe buscar con un origen ajeno a la red");
            } catch (IllegalArgumentException error) {
                assertTrue(error.getMessage().contains("origen"), error.getMessage());
            }
        }
    }

    @Test
    void seRechazaUnaMetaConIdRegistradoPeroOtrosDatos() {
        Estacion copia = new Estacion("metalurgicos", "Datos ajenos", 0, 0, false, true, "E");
        try {
            aEstrella.buscar(e("alameda"), copia, Contexto.porDefecto(), heuristica);
            fail("La heurística no debe usar coordenadas ajenas a la red");
        } catch (IllegalArgumentException error) {
            assertTrue(error.getMessage().contains("distinta de la registrada"), error.getMessage());
        }
    }

    @Test
    void unaHeuristicaNoFinitaNoEntraEnLaCola() {
        Heuristica invalida = new Heuristica() {
            @Override
            public double estimar(Estado estado, Estacion meta) {
                return Double.NaN;
            }

            @Override
            public String getNombre() {
                return "Heurística no válida de prueba";
            }
        };
        try {
            aEstrella.buscar(e("alameda"), e("metalurgicos"), Contexto.porDefecto(), invalida);
            fail("NaN no es un valor heurístico válido");
        } catch (IllegalArgumentException error) {
            assertTrue(error.getMessage().contains("finita"), error.getMessage());
        }
    }

    @Test
    void estacionCerradaComoDestinoNoEsValidaYSeSugiereOtra() {
        Incidencia cierre = Incidencia.enEstacion(TipoIncidencia.ESTACION_CERRADA, e("del_golfo"), 0, "");
        ResultadoBusqueda r = buscar("central", "del_golfo", contexto(false, CondicionClima.DESPEJADO, 0, cierre));
        assertFalse(r.hayRuta());
        assertTrue(r.getMensaje().contains("Destino no válido"));
        assertEquals(e("felix_u_gomez"), r.getSugerenciaDestino()); // la más cercana en línea recta
    }

    @Test
    void estacionCerradaImpideElTransbordo() {
        Incidencia cierre = Incidencia.enEstacion(TipoIncidencia.ESTACION_CERRADA, e("general_i_zaragoza"), 0, "");
        ResultadoBusqueda r = buscar("alameda", "metalurgicos", contexto(false, CondicionClima.DESPEJADO, 0, cierre));
        assertEquals(lista("cuauhtemoc", "felix_u_gomez"), transbordos(r));
    }

    @Test
    void escaleraAveriadaEncareceElTransbordoYCambiaLaRuta() {
        // Por Zaragoza pasaría a 840 + 120 = 960 s; por Cuauhtémoc y Félix son 900 s
        Incidencia escalera = Incidencia.enEstacion(TipoIncidencia.ESCALERA_AVERIADA, e("general_i_zaragoza"), 120, "");
        ResultadoBusqueda r = buscar("alameda", "metalurgicos", contexto(false, CondicionClima.DESPEJADO, 0, escalera));
        assertEquals(lista("cuauhtemoc", "felix_u_gomez"), transbordos(r));
        assertEquals(900, r.getCoste(), EPS);
    }

    @Test
    void ascensorAveriadoSoloAfectaConMovilidadReducida() {
        Incidencia ascensor = Incidencia.enEstacion(TipoIncidencia.ASCENSOR_AVERIADO, e("general_i_zaragoza"), 0, "");

        ResultadoBusqueda sinMovilidadReducida = buscar("alameda", "metalurgicos", contexto(false, CondicionClima.DESPEJADO, 0, ascensor));
        assertEquals(lista("general_i_zaragoza"), transbordos(sinMovilidadReducida));

        // Con movilidad reducida: 120 + 360 + 240 + 270 + 120 = 1110 s
        ResultadoBusqueda conMovilidadReducida = buscar("alameda", "metalurgicos", contexto(true, CondicionClima.DESPEJADO, 0, ascensor));
        assertEquals(lista("cuauhtemoc", "felix_u_gomez"), transbordos(conMovilidadReducida));
        assertEquals(1110, conMovilidadReducida.getCoste(), EPS);
    }

    @Test
    void movilidadReducidaUsaElTiempoDeTransbordoAdaptado() {
        // 240 + 270 (transbordo adaptado en Zaragoza) + 420 = 930 s
        ResultadoBusqueda r = buscar("alameda", "metalurgicos", contexto(true, CondicionClima.DESPEJADO, 0));
        assertEquals(930, r.getCoste(), EPS);
    }

    @Test
    void origenConAscensorAveriadoNoEsValidoConMovilidadReducida() {
        Incidencia ascensor = Incidencia.enEstacion(TipoIncidencia.ASCENSOR_AVERIADO, e("mitras"), 0, "");
        ResultadoBusqueda r = buscar("mitras", "regina", contexto(true, CondicionClima.DESPEJADO, 0, ascensor));
        assertFalse(r.hayRuta());
        assertTrue(r.getMensaje().contains("Origen no válido"));
        assertEquals(e("simon_bolivar"), r.getSugerenciaOrigen());
    }

    @Test
    void itinerarioMitrasRegina() {
        ResultadoBusqueda r = buscar("mitras", "regina", Contexto.porDefecto());
        Itinerario it = Itinerario.construir(r, red, Contexto.porDefecto());
        List<PasoItinerario> pasos = it.getPasos();
        assertEquals(3, pasos.size());

        PasoViaje primero = (PasoViaje) pasos.get(0);
        assertEquals(Linea.L1, primero.getLinea());
        assertEquals(e("cuauhtemoc"), primero.getHasta());
        assertEquals(e("exposicion"), primero.getDireccion());
        assertEquals(5, primero.getParadas());

        PasoTransbordo transbordo = (PasoTransbordo) pasos.get(1);
        assertEquals(Linea.L1, transbordo.getDeLinea());
        assertEquals(Linea.L2, transbordo.getALinea());

        PasoViaje ultimo = (PasoViaje) pasos.get(2);
        assertEquals(e("sendero"), ultimo.getDireccion());
        assertEquals(2, ultimo.getParadas());
        assertEquals(1020, it.getTiempoRealSegundos(), EPS);
    }
}
