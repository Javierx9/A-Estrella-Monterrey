package es.upm.ia.metrorrey.modelo;

// Cálculos geográficos. 
public final class Geo {

    // Radio medio de la Tierra en metros. 
    public static final double RADIO_TIERRA_M = 6371000.0;

    private Geo() {
    }

    /**
     * Distancia en línea recta sobre la superficie terrestre, con la fórmula de Haversine.
     * Problema de solución directa: una expresión, sin bucles. Complejidad O(1).
     *
     * Es una distancia (métrica): si cumple la desigualdad triangular, algo que se usa para
     * demostrar que la heurística es consistente.
     *
     * @return distancia en metros (mayor o igual que 0)
     */
    public static double distanciaMetros(double lat1, double lon1, double lat2, double lon2) {
        validarCoordenadas(lat1, lon1);
        validarCoordenadas(lat2, lon2);
        // Pasamos las diferencias a radianes porque Haversine trabaja con esa unidad.
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        // Con estos valores calculamos la distancia angular entre los dos puntos.
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        // Limitamos el valor a 1 para evitar errores de redondeo al aplicar asin.
        return 2 * RADIO_TIERRA_M * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    public static double distanciaMetros(Estacion a, Estacion b) {
        if (a == null || b == null) {
            throw new IllegalArgumentException("La distancia necesita dos estaciones");
        }
        return distanciaMetros(a.getLatitud(), a.getLongitud(), b.getLatitud(), b.getLongitud());
    }

    // Comprueba el dominio de la distancia geográfica antes de usarla en h(n). 
    static void validarCoordenadas(double latitud, double longitud) {
        if (!Double.isFinite(latitud) || latitud < -90 || latitud > 90) {
            throw new IllegalArgumentException("La latitud debe ser finita y estar entre -90 y 90 grados");
        }
        if (!Double.isFinite(longitud) || longitud < -180 || longitud > 180) {
            throw new IllegalArgumentException("La longitud debe ser finita y estar entre -180 y 180 grados");
        }
    }
}
