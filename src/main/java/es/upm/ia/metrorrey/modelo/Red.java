package es.upm.ia.metrorrey.modelo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Grafo del metro.
 *
 * Los nodos son estados (estación, línea). Hay dos tipos de aristas: tramos (misma línea,
 * estaciones consecutivas) y transbordos (misma estación, distinta línea). Cada arista se guarda
 * en los dos sentidos.
 *
 * Representación: lista de adyacencia con un {@code HashMap<Estado, List<Arista>>}.
 * Obtener los sucesores de un estado cuesta O(1) más el número de sucesores.
 *
 * La red no cambia después de construirse: incidencias, clima y accesibilidad no modifican el
 * grafo, sino el coste que se calcula para cada arista durante la búsqueda (clase FuncionCoste).
 */
public class Red {

    // Estaciones por identificador. LinkedHashMap conserva el orden del CSV. 
    private final Map<String, Estacion> estacionesPorId = new LinkedHashMap<String, Estacion>();
    // Estaciones de cada línea en orden, de un extremo al otro. 
    private final Map<Linea, List<Estacion>> secuencias = new HashMap<Linea, List<Estacion>>();
    // Líneas que pasan por cada estación. 
    private final Map<Estacion, List<Linea>> lineasPorEstacion = new HashMap<Estacion, List<Linea>>();
    // Lista de adyacencia: aristas que salen de cada estado. 
    private final Map<Estado, List<Arista>> adyacencia = new HashMap<Estado, List<Arista>>();
    // Aquí guardamos los tramos y transbordos que recibimos al crear la red.
    private final List<Arista> tramos;
    private final List<Arista> transbordos;
    private Arista tramoMasRapido;
    private double velocidadMaximaMs;

    /**
     * Construye el grafo.
     *
     * Pre: los tramos de cada línea van en orden, de un extremo al otro; los
     * transbordos unen dos líneas que pasan por la misma estación; todos los tiempos son positivos.
     *
     * @param estaciones todas las estaciones
     * @param tramos  tramos en un solo sentido
     * @param transbordos transbordos en un solo sentido
     * @throws IllegalArgumentException si los datos no cumplen las precondiciones
     */
    public Red(List<Estacion> estaciones, List<Arista> tramos, List<Arista> transbordos) {
        // Primero guardamos las estaciones para comprobar después las conexiones.
        if (estaciones == null || tramos == null || transbordos == null) {
            throw new IllegalArgumentException("La red necesita las listas de estaciones, tramos y transbordos");
        }
        for (Estacion e : estaciones) {
            if (e == null) {
                throw new IllegalArgumentException("La lista de estaciones contiene un elemento nulo");
            }
            if (estacionesPorId.containsKey(e.getId())) {
                throw new IllegalArgumentException("Estación duplicada: " + e.getId());
            }
            estacionesPorId.put(e.getId(), e);
        }
        this.tramos = new ArrayList<Arista>(tramos);
        this.transbordos = new ArrayList<Arista>(transbordos);

        // Con los tramos vamos formando el recorrido de cada línea en el orden recibido.
        for (Arista t : this.tramos) {
            validarTramo(t);
            anadirASecuencia(t);
        }
        calcularLineasPorEstacion();

        // Guardamos cada tramo en los dos sentidos para poder viajar de ida y vuelta.
        for (Arista t : this.tramos) {
            anadirArista(t);
            anadirArista(t.inversa());
        }
        // También guardamos los transbordos en los dos sentidos.
        for (Arista t : this.transbordos) {
            validarTransbordo(t);
            validarTransbordoUnico(t);
            anadirArista(t);
            anadirArista(t.inversa());
        }
        calcularVelocidadMaxima();
    }

  
    // Comprobamos que el tramo una estaciones de la misma línea y que estén registradas.
    private void validarTramo(Arista t) {
        if (t == null) {
            throw new IllegalArgumentException("La lista de tramos contiene un elemento nulo");
        }
        if (t.esTransbordo()) {
            throw new IllegalArgumentException("Se esperaba un tramo: " + t);
        }
        if (t.getOrigen().getLinea() != t.getDestino().getLinea()) {
            throw new IllegalArgumentException("Un tramo debe unir estaciones de la misma línea: " + t);
        }
        comprobarEstacionRegistrada(t.getOrigen().getEstacion());
        comprobarEstacionRegistrada(t.getDestino().getEstacion());
        if (t.getSegundos() <= 0) {
            throw new IllegalArgumentException("El tiempo del tramo debe ser positivo: " + t);
        }
    }

    // Aquí comprobamos que el transbordo se haga en la misma estación y cambie de línea.
    private void validarTransbordo(Arista t) {
        if (t == null) {
            throw new IllegalArgumentException("La lista de transbordos contiene un elemento nulo");
        }
        Estacion e = t.getOrigen().getEstacion();
        if (!t.esTransbordo()) {
            throw new IllegalArgumentException("Se esperaba un transbordo: " + t);
        }
        comprobarEstacionRegistrada(t.getOrigen().getEstacion());
        comprobarEstacionRegistrada(t.getDestino().getEstacion());
        if (!e.equals(t.getDestino().getEstacion())) {
            throw new IllegalArgumentException("Un transbordo debe ser en la misma estación: " + t);
        }
        if (t.getOrigen().getLinea() == t.getDestino().getLinea()) {
            throw new IllegalArgumentException("Un transbordo debe cambiar de línea: " + t);
        }
        List<Linea> lineas = getLineas(e);
        if (!lineas.contains(t.getOrigen().getLinea()) || !lineas.contains(t.getDestino().getLinea())) {
            throw new IllegalArgumentException("La estación " + e.getNombre()
                    + " no pertenece a las dos líneas del transbordo");
        }
        if (t.getSegundos() <= 0 || t.getSegundosMovilidadReducida() <= 0) {
            throw new IllegalArgumentException("El tiempo del transbordo debe ser positivo: " + t);
        }
    }

    // Comprueba los ya añadidos; un par de líneas es el mismo en ambos sentidos. 
    private void validarTransbordoUnico(Arista transbordo) {
        for (Arista existente : getSucesores(transbordo.getOrigen())) {
            if (existente.getDestino().equals(transbordo.getDestino())) {
                throw new IllegalArgumentException("Transbordo duplicado: " + transbordo);
            }
        }
    }

    // La estación del tramo tiene que ser exactamente la registrada con ese identificador. 
    private void comprobarEstacionRegistrada(Estacion e) {
        if (estacionesPorId.get(e.getId()) != e) {
            throw new IllegalArgumentException("Estación desconocida o distinta de la registrada: " + e.getId());
        }
    }

    // Añade el tramo al final de la secuencia de su línea, comprobando que va en orden. 
	
    // Vamos añadiendo las estaciones para mantener el orden de cada línea.
    private void anadirASecuencia(Arista t) {
        Linea linea = t.getOrigen().getLinea();
        List<Estacion> secuencia = secuencias.get(linea);
        if (secuencia == null) {
            secuencia = new ArrayList<Estacion>();
            secuencia.add(t.getOrigen().getEstacion());
            secuencias.put(linea, secuencia);
        } else {
            Estacion ultima = secuencia.get(secuencia.size() - 1);
            if (!ultima.equals(t.getOrigen().getEstacion())) {
                throw new IllegalArgumentException("Los tramos de " + linea + " no están en orden: después de llegar a "
                        + ultima.getNombre() + " aparece un tramo que sale de " + t.getOrigen().getEstacion().getNombre());
            }
        }
        if (secuencia.contains(t.getDestino().getEstacion())) {
            throw new IllegalArgumentException("La estación " + t.getDestino().getEstacion().getNombre()
                    + " aparece dos veces en " + linea);
        }
        secuencia.add(t.getDestino().getEstacion());
    }

    // Recorre las líneas en orden (L1, L2, L3) y anota qué líneas pasan por cada estación. 
    private void calcularLineasPorEstacion() {
        for (Linea linea : Linea.values()) {
            for (Estacion e : getSecuencia(linea)) {
                List<Linea> lineas = lineasPorEstacion.get(e);
                if (lineas == null) {
                    lineas = new ArrayList<Linea>();
                    lineasPorEstacion.put(e, lineas);
                }
                lineas.add(linea);
            }
        }
        for (Estacion e : estacionesPorId.values()) {
            if (!lineasPorEstacion.containsKey(e)) {
                throw new IllegalArgumentException("La estación " + e.getNombre() + " no aparece en ningún tramo");
            }
        }
    }

    // Guardamos la arista entre las conexiones que salen de su estado de origen.
    private void anadirArista(Arista a) {
        List<Arista> salientes = adyacencia.get(a.getOrigen());
        if (salientes == null) {
            salientes = new ArrayList<Arista>();
            adyacencia.put(a.getOrigen(), salientes);
        }
        salientes.add(a);
    }

    /**
     * Esquema de máximo: el tramo con mayor distancia en línea recta / tiempo.
     * La heurística divide la distancia entre esta velocidad, así que nunca sobreestima el
     * tiempo de ningún tramo (h admisible y consistente). Complejidad O(número de tramos).
     */
    private void calcularVelocidadMaxima() {
        if (tramos.isEmpty()) {
            throw new IllegalArgumentException("La red no tiene tramos");
        }
        // Empezamos con un tramo y buscamos cuál tiene la mayor velocidad.
        tramoMasRapido = tramos.get(0);
        velocidadMaximaMs = velocidad(tramoMasRapido);
        for (Arista t : tramos) {
            double v = velocidad(t);
            if (v > velocidadMaximaMs) {
                velocidadMaximaMs = v;
                tramoMasRapido = t;
            }
        }
        if (!Double.isFinite(velocidadMaximaMs) || velocidadMaximaMs <= 0) {
            throw new IllegalArgumentException("La red necesita algún tramo con distancia geográfica positiva");
        }
    }

    // Calculamos la velocidad usando la distancia entre estaciones y el tiempo del tramo.
    private static double velocidad(Arista tramo) {
        return Geo.distanciaMetros(tramo.getOrigen().getEstacion(), tramo.getDestino().getEstacion()) / tramo.getSegundos();
    }

    // consultas

    // Todas las estaciones, en el orden del CSV.
    public List<Estacion> getEstaciones() {
        return new ArrayList<Estacion>(estacionesPorId.values());
    }

    public boolean existeEstacion(String id) {
        return estacionesPorId.containsKey(id);
    }

    // @throws IllegalArgumentException si no hay ninguna estación con ese identificador
     
    public Estacion getEstacion(String id) {
        Estacion e = estacionesPorId.get(id);
        if (e == null) {
            throw new IllegalArgumentException("Estación desconocida: '" + id + "'");
        }
        return e;
    }

    // Estaciones de una línea en orden, de un extremo al otro. 
    public List<Estacion> getSecuencia(Linea linea) {
        List<Estacion> secuencia = secuencias.get(linea);
        List<Estacion> copia;
        if (secuencia == null) {
            copia = new ArrayList<Estacion>();
        } else {
            copia = new ArrayList<Estacion>(secuencia);
        }
        return copia;
    }

    // Líneas que pasan por la estación, en orden L1, L2, L3. 
    public List<Linea> getLineas(Estacion estacion) {
        List<Linea> lineas = lineasPorEstacion.get(estacion);
        List<Linea> copia;
        if (lineas == null) {
            copia = new ArrayList<Linea>();
        } else {
            copia = new ArrayList<Linea>(lineas);
        }
        return copia;
    }

    // Estados posibles en una estación: uno por cada línea que pasa por ella. 
	
    // Si una estación pertenece a varias líneas, creamos un estado para cada una.
    public List<Estado> getEstados(Estacion estacion) {
        List<Estado> estados = new ArrayList<Estado>();
        for (Linea linea : getLineas(estacion)) {
            estados.add(new Estado(estacion, linea));
        }
        return estados;
    }

    public boolean esEstacionDeTransbordo(Estacion estacion) {
        return getLineas(estacion).size() > 1;
    }

    // Aristas que salen de un estado.
    // Devolvemos una copia para que desde fuera no se modifiquen las conexiones de la red.
    public List<Arista> getSucesores(Estado estado) {
        List<Arista> salientes = adyacencia.get(estado);
        List<Arista> copia;
        if (salientes == null) {
            copia = new ArrayList<Arista>();
        } else {
            copia = new ArrayList<Arista>(salientes);
        }
        return copia;
    }

    //Tramos en un solo sentido, tal y como aparecen en los datos.
    public List<Arista> getTramos() {
        return new ArrayList<Arista>(tramos);
    }

    // Transbordos en un solo sentido, tal y como aparecen en los datos. 
    public List<Arista> getTransbordos() {
        return new ArrayList<Arista>(transbordos);
    }

    // Número de estados (estación, línea): suma de las estaciones de cada línea. 
	
    // Sumamos las estaciones de todas las líneas, contando cada combinación estación-línea.
    public int getNumeroEstados() {
        int total = 0;
        for (Linea linea : Linea.values()) {
            total = total + getSecuencia(linea).size();
        }
        return total;
    }

    /**
     * Estación terminal hacia la que circula el tren que va de {@code desde} a {@code hasta}.
     *
     * @throws IllegalArgumentException si alguna de las dos estaciones no está en la línea
     */
    public Estacion terminalHacia(Linea linea, Estacion desde, Estacion hasta) {
        List<Estacion> secuencia = getSecuencia(linea);
        int i = secuencia.indexOf(desde);
        int j = secuencia.indexOf(hasta);
        if (i < 0 || j < 0) {
            throw new IllegalArgumentException(desde.getNombre() + " y " + hasta.getNombre() + " no están en " + linea);
        }
        // Comparamos las posiciones de las estaciones para saber hacia qué terminal va el tren.
        Estacion terminal;
        if (j >= i) {
            terminal = secuencia.get(secuencia.size() - 1);
        } else {
            terminal = secuencia.get(0);
        }
        return terminal;
    }

    // Velocidad máxima (m/s) deducida de los datos. 
    public double getVelocidadMaximaMs() {
        return velocidadMaximaMs;
    }

    public Arista getTramoMasRapido() {
        return tramoMasRapido;
    }
}
