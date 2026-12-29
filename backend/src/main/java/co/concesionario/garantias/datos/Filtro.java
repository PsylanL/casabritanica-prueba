package co.concesionario.garantias.datos;

import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.EstadoSolicitud;

/** Cada criterio es opcional: null significa que no se filtra por él. */
public record Filtro(EstadoSolicitud estado, Aprobador aprobador, String texto) {
}
