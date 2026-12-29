package co.concesionario.garantias.web;

import java.time.LocalDate;

import co.concesionario.garantias.dominio.Aprobador;

/** El aprobador es null mientras no se conozca el valor de la pieza. */
record RespuestaCobertura(int mesesGarantia, LocalDate vence, boolean vigente, Aprobador aprobador) {
}
