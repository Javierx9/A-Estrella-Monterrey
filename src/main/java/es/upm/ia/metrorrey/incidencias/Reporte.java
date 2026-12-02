package es.upm.ia.metrorrey.incidencias;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/* Reporte de una incidencia hecho por un usuario: la incidencia, quien la reporto, su estado, qué
   usuarios han confirmado que sigue ahi o han dicho que ya no esta y en qué punto esta su
   comprobacion por el personal de la estacion */
public final class Reporte {

    private final Incidencia incidencia;
    private final String autor; // id del usuario
    private final EstadoReporte estado;
    private final List<String> confirmaciones;  // ids de los usuarios que han confirmado que sigue ahi
    private final List<String> contradicciones; // ids de los usuarios que han dicho que ya no esta
    private final Comprobacion comprobacion;

    // Constructor para un reporte que no se ha comprobado todavia
    public Reporte(Incidencia incidencia, String autor, EstadoReporte estado,
                   List<String> confirmaciones, List<String> contradicciones) {

        if(incidencia == null || estado == null || autor == null
                || (!autor.isEmpty() && !Usuario.esIdValido(autor))) {
            throw new IllegalArgumentException("Un reporte necesita incidencia, estado y un autor válido");
        }

        this.incidencia = incidencia;
        this.autor = autor;
        this.estado = estado;
        this.confirmaciones = copiaValidada(confirmaciones, autor); // por si se modifica confirmaciones hacemos copia
        this.contradicciones = copiaValidada(contradicciones, autor);
        this.comprobacion = Comprobacion.NINGUNA;
    }

    // Constructor que indica también en qué punto está la comprobación
    public Reporte(Incidencia incidencia, String autor, EstadoReporte estado,
                   List<String> confirmaciones, List<String> contradicciones, Comprobacion comprobacion) {
        if(incidencia == null || estado == null || comprobacion == null || autor == null
                || (!autor.isEmpty() && !Usuario.esIdValido(autor))) {
            throw new IllegalArgumentException("Un reporte necesita incidencia, estado, comprobación y un autor válido");
        }

        this.incidencia = incidencia;
        this.autor = autor;
        this.estado = estado;
        this.confirmaciones = copiaValidada(confirmaciones, autor);
        this.contradicciones = copiaValidada(contradicciones, autor);
        this.comprobacion = comprobacion;
    }

    // Reporte nuevo de un usuario: pendiente y sin confirmaciones
    public static Reporte nuevo(Incidencia incidencia, String autor) {
        return new Reporte(incidencia, autor, EstadoReporte.PENDIENTE, new ArrayList<String>(), new ArrayList<String>());
    }

    // Comprueba los identificadores de los usuarios, evita duplicados y devuelve una copia que no se puede modificar
    private static List<String> copiaValidada(List<String> usuarios, String autor) {
        if(usuarios == null) {
            throw new IllegalArgumentException("Falta la lista de usuarios del reporte");
        }
        List<String> copia = new ArrayList<>();
        for(String id : usuarios) {
            if(!Usuario.esIdValido(id) || id.equals(autor) || copia.contains(id)) {
                throw new IllegalArgumentException("Usuario " + id + " repetido, vacío o igual al autor en el reporte");
            }
            copia.add(id);
        }

        // devolvemos una copia de la lista de confirmaciones o contradicciones impidiendo que se pueda modificar desde otra clase
        return List.copyOf(copia);
    }

    public Incidencia getIncidencia() {
        return incidencia;
    }

    public String getAutor() {
        return autor;
    }

    public EstadoReporte getEstado() {
        return estado;
    }

    public List<String> getConfirmaciones() {
        return confirmaciones;
    }

    public List<String> getContradicciones() {
        return contradicciones;
    }

    public Comprobacion getComprobacion() {
        return comprobacion;
    }

    // solo si la incidencia esta confirmada afecta a la ruta
    public boolean afectaALaRuta() {
        return estado == EstadoReporte.CONFIRMADA;
    }

    // Devuelve una copia del reporte con un estado diferente
    public Reporte conEstado(EstadoReporte nuevoEstado) {
        return new Reporte(incidencia, autor, nuevoEstado, confirmaciones, contradicciones, comprobacion);
    }

    // Devuelve una copia del reporte añadiendo una confirmación de usuario
    public Reporte conConfirmacion(String usuario) {
        List<String> nuevas = new ArrayList<>(confirmaciones);
        nuevas.add(usuario);
        return new Reporte(incidencia, autor, estado, nuevas, contradicciones, comprobacion);
    }

    // Devuelve una copia del reporte añadiendo una contradicción de usuario
    public Reporte conContradiccion(String usuario) {
        List<String> nuevas = new ArrayList<>(contradicciones);
        nuevas.add(usuario);
        return new Reporte(incidencia, autor, estado, confirmaciones, nuevas, comprobacion);
    }

    // Devuelve una copia del reporte con una comprobación diferente
    public Reporte conComprobacion(Comprobacion nueva) {
        return new Reporte(incidencia, autor, estado, confirmaciones, contradicciones, nueva);
    }

    /* Sobrescribimos equals porque queremos comparar el contenido de dos reportes,
       no solamente comprobar si son el mismo objeto en memoria */
    @Override
    public boolean equals(Object otro) {
        boolean iguales;
        if(this == otro) {
            iguales = true;
        } else if(otro == null || getClass() != otro.getClass()) {
            iguales = false;
        } else {
            Reporte r = (Reporte) otro;
            iguales = incidencia.equals(r.incidencia) && autor.equals(r.autor) && estado == r.estado
                    && confirmaciones.equals(r.confirmaciones) && contradicciones.equals(r.contradicciones)
                    && comprobacion == r.comprobacion;
        }
        return iguales;
    }

    // Sobrescribimos hashCode para que dos reportes iguales tengan también el mismo hash
    @Override
    public int hashCode() {
        return Objects.hash(incidencia, autor, estado, confirmaciones, contradicciones, comprobacion);
    }

    @Override
    public String toString() {
        return incidencia.getResumen() + " [" + estado.getEtiqueta() + "]";
    }
}