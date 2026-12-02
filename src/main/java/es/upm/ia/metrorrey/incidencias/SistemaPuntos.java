package es.upm.ia.metrorrey.incidencias;

import java.util.ArrayList;
import java.util.List;

/* Reglas de los reportes y de los puntos.
   Un reporte nuevo queda pendiente y todavía no cambia las rutas. Cuando otros usuarios confirman que
   sigue ahí (2, o 1 si el autor es fiable) pasa a confirmado y A* ya lo tiene en cuenta. Reportar una
   incidencia que ya está abierta cuenta como una confirmación más, y decir que ya no está no quita
   puntos a nadie.
   El administrador tiene la última palabra: pide al personal que la compruebe y, según lo que digan,
   la da por resuelta cuando ya está arreglada o por falsa si no la han encontrado.
   Los puntos no se guardan, se calculan cada vez con los reportes y los canjes, así no se pueden
   cobrar dos veces. Las acciones no tocan la lista que reciben: devuelven una nueva o lanzan una
   excepción si el usuario no puede hacer esa acción */
public final class SistemaPuntos {

    // Para saber si un usuario es fiable
    public static final int MINIMO_COMPROBADOS_FIABLE = 3;
    public static final double PROPORCION_FIABLE = 0.8;
    // Confirmaciones que necesita un reporte según si su autor es fiable o no
    public static final int CONFIRMACIONES_SI_FIABLE = 1;
    public static final int CONFIRMACIONES_NORMAL = 2;

    private SistemaPuntos() {
    }

    // Reportes del usuario que han resultado ser reales (confirmados o resueltos)
    public static int reportesReales(String usuario, List<Reporte> reportes) {
        int total = 0;
        for (Reporte r : reportes) {
            if (r.getAutor().equals(usuario) && r.getEstado().esReal()) {
                total++;
            }
        }
        return total;
    }

    // Reportes del usuario que el administrador ha dado por falsos
    public static int reportesFalsos(String usuario, List<Reporte> reportes) {
        int total = 0;
        for (Reporte r : reportes) {
            if (r.getAutor().equals(usuario) && r.getEstado() == EstadoReporte.FALSA) {
                total++;
            }
        }
        return total;
    }

    // Fiable: al menos 3 reportes comprobados y como mínimo el 80 por ciento reales
    public static boolean esFiable(String usuario, List<Reporte> reportes) {
        int reales = reportesReales(usuario, reportes);
        int comprobados = reales + reportesFalsos(usuario, reportes);
        return comprobados >= MINIMO_COMPROBADOS_FIABLE && reales >= PROPORCION_FIABLE * comprobados;
    }

    // Confirmaciones que necesita un reporte de este autor para pasar a confirmado
    public static int confirmacionesNecesarias(String autor, List<Reporte> reportes) {
        int necesarias = CONFIRMACIONES_NORMAL;
        if (esFiable(autor, reportes)) {
            necesarias = CONFIRMACIONES_SI_FIABLE;
        }
        return necesarias;
    }

    // Un usuario normal puede confirmar una sola vez un reporte abierto que no sea suyo
    public static boolean puedeConfirmar(Reporte reporte, Usuario usuario) {
        return reporte != null && usuario != null && usuario.ganaPuntos() && reporte.getEstado().estaAbierta()
                && !reporte.getAutor().equals(usuario.getId()) && !reporte.getConfirmaciones().contains(usuario.getId());
    }

    // Un usuario normal puede decir una sola vez que ya no está un reporte abierto que no sea suyo
    public static boolean puedeContradecir(Reporte reporte, Usuario usuario) {
        return reporte != null && usuario != null && usuario.ganaPuntos() && reporte.getEstado().estaAbierta()
                && !reporte.getAutor().equals(usuario.getId()) && !reporte.getContradicciones().contains(usuario.getId());
    }

    // El autor puede retirar su reporte mientras siga pendiente
    public static boolean puedeRetirar(Reporte reporte, Usuario usuario) {
        return reporte != null && usuario != null && reporte.getEstado() == EstadoReporte.PENDIENTE
                && reporte.getAutor().equals(usuario.getId());
    }

    // El administrador puede pedir que se compruebe un reporte abierto si no se está comprobando ya
    public static boolean puedePedirComprobacion(Reporte reporte, Usuario usuario) {
        return reporte != null && usuario != null && usuario.esAdmin() && reporte.getEstado().estaAbierta()
                && reporte.getComprobacion() != Comprobacion.PEDIDA;
    }

    // El personal solo responde si el administrador le ha pedido la comprobación
    public static boolean puedeResponderComprobacion(Reporte reporte, Usuario usuario) {
        return reporte != null && usuario != null && usuario.esPersonal() && reporte.getEstado().estaAbierta()
                && reporte.getComprobacion() == Comprobacion.PEDIDA;
    }

    // El administrador solo da por resuelta una incidencia que el personal ha comprobado
    public static boolean puedeMarcarResuelta(Reporte reporte, Usuario usuario) {
        return reporte != null && usuario != null && usuario.esAdmin() && reporte.getEstado().estaAbierta()
                && reporte.getComprobacion() == Comprobacion.COMPROBADA;
    }

    // El administrador solo da por falsa una incidencia que el personal no ha encontrado
    public static boolean puedeMarcarFalsa(Reporte reporte, Usuario usuario) {
        return reporte != null && usuario != null && usuario.esAdmin() && reporte.getEstado().estaAbierta()
                && reporte.getComprobacion() == Comprobacion.NO_ENCONTRADA;
    }

    // Reporta una incidencia. Si ya había un reporte abierto de la misma cuenta como confirmación de ese,
    // y si la reporta el personal o el administrador queda confirmada directamente
    public static List<Reporte> reportar(List<Reporte> reportes, Incidencia incidencia, Usuario usuario) {
        if (reportes == null || incidencia == null || usuario == null) {
            throw new IllegalArgumentException("Faltan datos para reportar la incidencia");
        }
        List<Reporte> nuevos = new ArrayList<Reporte>(reportes);
        int duplicado = buscarDuplicado(reportes, incidencia);
        if (duplicado >= 0 && !usuario.ganaPuntos()) {
            nuevos.set(duplicado, reportes.get(duplicado).conEstado(EstadoReporte.CONFIRMADA));
        } else if (duplicado >= 0) {
            Reporte existente = reportes.get(duplicado);
            if (!puedeConfirmar(existente, usuario)) {
                throw new IllegalArgumentException("Esta incidencia ya la habías reportado o confirmado");
            }
            nuevos.set(duplicado, confirmado(existente, usuario, reportes));
        } else if (!usuario.ganaPuntos()) {
            nuevos.add(new Reporte(incidencia, usuario.getId(), EstadoReporte.CONFIRMADA,
                    new ArrayList<String>(), new ArrayList<String>()));
        } else {
            nuevos.add(Reporte.nuevo(incidencia, usuario.getId()));
        }
        return nuevos;
    }

    // El usuario confirma que la incidencia sigue ahí. Con las suficientes el reporte pasa a confirmado
    public static List<Reporte> confirmar(List<Reporte> reportes, int indice, Usuario usuario) {
        Reporte reporte = reporte(reportes, indice);
        if (!puedeConfirmar(reporte, usuario)) {
            throw new IllegalArgumentException("No puedes confirmar este reporte");
        }
        List<Reporte> nuevos = new ArrayList<Reporte>(reportes);
        nuevos.set(indice, confirmado(reporte, usuario, reportes));
        return nuevos;
    }

    // El usuario avisa de que la incidencia ya no está. No le quita puntos a nadie
    public static List<Reporte> contradecir(List<Reporte> reportes, int indice, Usuario usuario) {
        Reporte reporte = reporte(reportes, indice);
        if (!puedeContradecir(reporte, usuario)) {
            throw new IllegalArgumentException("No puedes marcar este reporte");
        }
        List<Reporte> nuevos = new ArrayList<Reporte>(reportes);
        nuevos.set(indice, reporte.conContradiccion(usuario.getId()));
        return nuevos;
    }

    // El autor quita su reporte pendiente de la lista, sin ganar ni perder puntos
    public static List<Reporte> retirar(List<Reporte> reportes, int indice, Usuario usuario) {
        Reporte reporte = reporte(reportes, indice);
        if (!puedeRetirar(reporte, usuario)) {
            throw new IllegalArgumentException("Solo puedes retirar tus reportes pendientes");
        }
        List<Reporte> nuevos = new ArrayList<Reporte>(reportes);
        nuevos.remove(indice);
        return nuevos;
    }

    // El administrador pide al personal de la estación que vaya a comprobar la incidencia
    public static List<Reporte> pedirComprobacion(List<Reporte> reportes, int indice, Usuario usuario) {
        Reporte reporte = reporte(reportes, indice);
        if (!puedePedirComprobacion(reporte, usuario)) {
            throw new IllegalArgumentException("Solo el administrador puede pedir que se compruebe un reporte abierto");
        }
        return conReporte(reportes, indice, reporte.conComprobacion(Comprobacion.PEDIDA));
    }

    // El personal responde a la comprobación. Si la ha encontrado el reporte pasa a confirmado y cambia
    // las rutas. Que esté comprobada no quiere decir que esté resuelta, sigue ahí hasta que la arreglen
    public static List<Reporte> responderComprobacion(List<Reporte> reportes, int indice, Usuario usuario,
                                                      boolean encontrada) {
        Reporte reporte = reporte(reportes, indice);
        if (!puedeResponderComprobacion(reporte, usuario)) {
            throw new IllegalArgumentException("Solo el personal de la estación responde a una comprobación pedida");
        }
        Reporte nuevo = reporte.conComprobacion(Comprobacion.NO_ENCONTRADA);
        if (encontrada) {
            nuevo = reporte.conComprobacion(Comprobacion.COMPROBADA).conEstado(EstadoReporte.CONFIRMADA);
        }
        return conReporte(reportes, indice, nuevo);
    }

    // El administrador da la incidencia por resuelta cuando ya está arreglada
    public static List<Reporte> marcarResuelta(List<Reporte> reportes, int indice, Usuario usuario) {
        Reporte reporte = reporte(reportes, indice);
        if (!puedeMarcarResuelta(reporte, usuario)) {
            throw new IllegalArgumentException("Solo el administrador da por resuelta una incidencia que el personal "
                    + "ha comprobado");
        }
        return conReporte(reportes, indice, reporte.conEstado(EstadoReporte.RESUELTA));
    }

    // El administrador da el reporte por falso porque el personal no ha encontrado la incidencia
    public static List<Reporte> marcarFalsa(List<Reporte> reportes, int indice, Usuario usuario) {
        Reporte reporte = reporte(reportes, indice);
        if (!puedeMarcarFalsa(reporte, usuario)) {
            throw new IllegalArgumentException("Solo el administrador da por falso un reporte que el personal no ha "
                    + "encontrado");
        }
        return conReporte(reportes, indice, reporte.conEstado(EstadoReporte.FALSA));
    }

    // Copia de la lista con el reporte de esa posición cambiado
    private static List<Reporte> conReporte(List<Reporte> reportes, int indice, Reporte nuevo) {
        List<Reporte> nuevos = new ArrayList<Reporte>(reportes);
        nuevos.set(indice, nuevo);
        return nuevos;
    }

    // Añade la confirmación y, si ya llega a las necesarias, pasa el reporte a confirmado
    private static Reporte confirmado(Reporte reporte, Usuario usuario, List<Reporte> reportes) {
        Reporte nuevo = reporte.conConfirmacion(usuario.getId());
        if (nuevo.getEstado() == EstadoReporte.PENDIENTE
                && nuevo.getConfirmaciones().size() >= confirmacionesNecesarias(reporte.getAutor(), reportes)) {
            nuevo = nuevo.conEstado(EstadoReporte.CONFIRMADA);
        }
        return nuevo;
    }

    // Reporte de esa posición, o una excepción si no hay ninguno seleccionado
    private static Reporte reporte(List<Reporte> reportes, int indice) {
        if (reportes == null || indice < 0 || indice >= reportes.size()) {
            throw new IllegalArgumentException("No hay ningún reporte seleccionado");
        }
        return reportes.get(indice);
    }

    // Dos incidencias son la misma si son del mismo tipo y en el mismo sitio (misma estación o mismo
    // tramo en cualquier sentido), aunque cambien el tiempo o la descripción
    public static boolean esLaMismaIncidencia(Incidencia a, Incidencia b) {
        boolean misma = a.getTipo() == b.getTipo();
        if (misma && a.getTipo().esDeTramo()) {
            boolean mismoSentido = a.getEstacion().equals(b.getEstacion()) && a.getEstacion2().equals(b.getEstacion2());
            boolean sentidoContrario = a.getEstacion().equals(b.getEstacion2()) && a.getEstacion2().equals(b.getEstacion());
            misma = a.getLinea() == b.getLinea() && (mismoSentido || sentidoContrario);
        } else if (misma) {
            misma = a.getEstacion().equals(b.getEstacion());
        }
        return misma;
    }

    // Busca el reporte abierto de la misma incidencia y devuelve su posición, o -1 si no hay
    public static int buscarDuplicado(List<Reporte> reportes, Incidencia incidencia) {
        int encontrado = -1;
        int i = 0;
        while (i < reportes.size() && encontrado < 0) {
            Reporte r = reportes.get(i);
            if (r.getEstado().estaAbierta() && esLaMismaIncidencia(r.getIncidencia(), incidencia)) {
                encontrado = i;
            }
            i++;
        }
        return encontrado;
    }

    // Historial de puntos del usuario, sacado de los reportes y los canjes. Un reporte suyo que es real
    // suma 10, si además se resuelve suma 3 más y si era falso resta 15. Confirmar uno que resulta real
    // suma 5 y cada canje resta lo que cuesta. El personal y el administrador no tienen puntos
    public static List<Movimiento> movimientos(Usuario usuario, List<Reporte> reportes, List<Canje> canjes) {
        List<Movimiento> lista = new ArrayList<Movimiento>();
        if (usuario.ganaPuntos()) {
            String id = usuario.getId();
            for (Reporte r : reportes) {
                String detalle = r.getIncidencia().getResumen();
                if (r.getAutor().equals(id) && r.getEstado().esReal()) {
                    lista.add(movimiento(AccionRecompensa.REPORTE_CONFIRMADO, detalle));
                }
                if (r.getAutor().equals(id) && r.getEstado() == EstadoReporte.RESUELTA) {
                    lista.add(movimiento(AccionRecompensa.ARREGLADA_GRACIAS_AL_REPORTE, detalle));
                }
                if (r.getAutor().equals(id) && r.getEstado() == EstadoReporte.FALSA) {
                    lista.add(movimiento(AccionRecompensa.REPORTE_FALSO, detalle));
                }
                if (r.getConfirmaciones().contains(id) && r.getEstado().esReal()) {
                    lista.add(movimiento(AccionRecompensa.CONFIRMAR_QUE_SIGUE, detalle));
                }
            }
            for (Canje c : canjes) {
                if (c.getUsuario().equals(id)) {
                    lista.add(new Movimiento("Canje: " + c.getRecompensa().getNombre(), c.getFecha(), -c.getRecompensa().getPuntos()));
                }
            }
        }
        return lista;
    }

    private static Movimiento movimiento(AccionRecompensa accion, String detalle) {
        return new Movimiento(accion.getAccion(), detalle, accion.getPuntos());
    }

    // Suma de todo el historial. Puede salir negativo por los reportes falsos
    public static int saldo(Usuario usuario, List<Reporte> reportes, List<Canje> canjes) {
        int total = 0;
        for (Movimiento m : movimientos(usuario, reportes, canjes)) {
            total = total + m.getPuntos();
        }
        return total;
    }

    // Solo un usuario normal con puntos suficientes puede canjear
    public static boolean puedeCanjear(Usuario usuario, CanjePuntos recompensa, List<Reporte> reportes,
                                       List<Canje> canjes) {
        return usuario != null && usuario.ganaPuntos() && recompensa != null
                && saldo(usuario, reportes, canjes) >= recompensa.getPuntos();
    }

    // Crea el canje con la fecha en formato AAAA-MM-DD. Si no puede canjear lanza una excepción
    public static Canje canjear(Usuario usuario, CanjePuntos recompensa, List<Reporte> reportes, List<Canje> canjes,
                                String fecha) {
        if (!puedeCanjear(usuario, recompensa, reportes, canjes)) {
            throw new IllegalArgumentException("Saldo insuficiente para canjear " + recompensa.getNombre()
                    + " (hacen falta " + recompensa.getPuntos() + " puntos)");
        }
        return new Canje(usuario.getId(), recompensa, fecha);
    }

    // Incidencias que cambian el coste de las rutas: solo las de los reportes confirmados
    public static List<Incidencia> incidenciasQueAfectanALaRuta(List<Reporte> reportes) {
        List<Incidencia> incidencias = new ArrayList<Incidencia>();
        for (Reporte r : reportes) {
            if (r.afectaALaRuta()) {
                incidencias.add(r.getIncidencia());
            }
        }
        return incidencias;
    }
}
