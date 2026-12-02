package es.upm.ia.metrorrey.busqueda;

/*
 * Resultado de evaluar una arista. Si está bloqueada, se guarda el motivo. Para una
 * arista utilizable, el tiempo estimado es la suma de base, clima e incidencias. El
 * coste que A* suma a g(n) incluye además la penalización por preferencia. Los cuatro
 * componentes se expresan en segundos.
 */
public class CosteArista {

    private final boolean bloqueada;
    private final String motivoBloqueo;
    private final double base;
    private final double clima;
    private final double incidencias;
    private final double preferencia;

    private CosteArista(boolean bloqueada, String motivoBloqueo, double base, double clima,
                        double incidencias, double preferencia) {
        this.bloqueada = bloqueada;
        this.motivoBloqueo = motivoBloqueo;
        this.base = base;
        this.clima = clima;
        this.incidencias = incidencias;
        this.preferencia = preferencia;
    }

    // A* comprueba el bloqueo antes de sumar el coste o encolar el sucesor.
    public static CosteArista bloqueada(String motivo) {
        return new CosteArista(true, motivo, 0, 0, 0, 0);
    }

    /**
     * @param base        tiempo de los datos
     * @param clima       tiempo añadido por el clima
     * @param incidencias tiempo añadido por incidencias
     * @param preferencia penalización por preferencia del usuario (no es tiempo real)
     */
    public static CosteArista conTiempos(double base, double clima, double incidencias, double preferencia) {
        validarTiempo(base, "base");
        validarTiempo(clima, "clima");
        validarTiempo(incidencias, "incidencias");
        validarTiempo(preferencia, "preferencia");
        if (!Double.isFinite(base + clima + incidencias + preferencia)) {
            throw new IllegalArgumentException("El coste total debe ser finito");
        }
        return new CosteArista(false, "", base, clima, incidencias, preferencia);
    }

    private static void validarTiempo(double tiempo, String concepto) {
        if (!Double.isFinite(tiempo) || tiempo < 0) {
            throw new IllegalArgumentException("El tiempo de " + concepto + " debe ser finito y no negativo");
        }
    }

    public boolean esBloqueada() {
        return bloqueada;
    }

    public String getMotivoBloqueo() {
        return motivoBloqueo;
    }

    public double getBase() {
        return base;
    }

    public double getClima() {
        return clima;
    }

    public double getIncidencias() {
        return incidencias;
    }

    public double getPreferencia() {
        return preferencia;
    }

    public double getTotal() {
        return base + clima + incidencias + preferencia;
    }

    public double getTiempoReal() {
        return base + clima + incidencias;
    }
}
