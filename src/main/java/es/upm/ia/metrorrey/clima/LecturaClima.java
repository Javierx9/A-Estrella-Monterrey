package es.upm.ia.metrorrey.clima;

/** Datos meteorológicos actuales devueltos por la API. Es inmutable. */
public class LecturaClima {

    private final double temperaturaC;
    private final double precipitacionMm;
    private final int codigoTiempo;
    private final CondicionClima condicion;
    private final String hora;

    /**
     * @param temperaturaC    temperatura a 2 m (°C)
     * @param precipitacionMm precipitación (mm)
     * @param codigoTiempo    código WMO del estado del cielo
     * @param condicion       clasificación usada por la búsqueda
     * @param hora            hora local de la medición
     */
    public LecturaClima(double temperaturaC, double precipitacionMm, int codigoTiempo,
                        CondicionClima condicion, String hora) {
        this.temperaturaC = temperaturaC;
        this.precipitacionMm = precipitacionMm;
        this.codigoTiempo = codigoTiempo;
        this.condicion = condicion;
        this.hora = hora;
    }

    public double getTemperaturaC() {
        return temperaturaC;
    }

    public double getPrecipitacionMm() {
        return precipitacionMm;
    }

    public int getCodigoTiempo() {
        return codigoTiempo;
    }

    public CondicionClima getCondicion() {
        return condicion;
    }

    public String getHora() {
        return hora;
    }
}
