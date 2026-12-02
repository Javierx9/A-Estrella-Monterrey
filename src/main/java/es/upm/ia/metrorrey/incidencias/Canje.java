package es.upm.ia.metrorrey.incidencias;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

// Canje de puntos hecho por un usuario: qué recompensa y en qué fecha
public final class Canje {

    private final String usuario; // id usuario
    private final CanjePuntos recompensa;
    private final String fecha;

    public Canje(String usuario, CanjePuntos recompensa, String fecha) {
        if(!Usuario.esIdValido(usuario) || recompensa == null || fecha == null) {
            throw new IllegalArgumentException("Canje no válido");
        }

        try{
            LocalDate.parse(fecha);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Canje no válido");
        }

        this.usuario = usuario;
        this.recompensa = recompensa;
        this.fecha = fecha;
    }

    // Gets de las variables
    public String getUsuario() {
        return usuario;
    }

    public CanjePuntos getRecompensa() {
        return recompensa;
    }

    public String getFecha() {
        return fecha;
    }

    @Override
    public boolean equals(Object otro) {
        boolean iguales;
        if(this == otro) {
            iguales = true;
        } else if(otro == null || getClass() != otro.getClass()) {
            iguales = false;
        } else{
            Canje c = (Canje) otro;
            iguales = usuario.equals(c.usuario) && recompensa == c.recompensa && fecha.equals(c.fecha);
        }
        return iguales;
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(usuario, recompensa, fecha);
    }
}
