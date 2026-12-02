package es.upm.ia.metrorrey.interfaz;

import es.upm.ia.metrorrey.modelo.Estacion;

/*
 * Interfaz para que el mapa y el panel de resultados puedan avisar a la ventana principal
 * cuando el usuario hace clic en una estación. Así el mapa no necesita conocer la ventana,
 * solo sabe que "alguien" implementa estos métodos (en nuestro caso, VentanaPrincipal)
 */
public interface AccionesUsuario {
    // El usuario ha elegido esta estación como origen (desde el menú del mapa o una sugerencia)
    void elegirOrigen(Estacion estacion);
    // Lo mismo pero como destinoo
    void elegirDestino(Estacion estacion);
    // Abre el diálogo para añadir una incidencia en esa estación
    void anadirIncidenciaEn(Estacion estacion);
}
