package co.concesionario.garantias.dominio;

/** Un tipo de pieza del catálogo. El código es lo que se guarda en la solicitud. */
public record TipoPieza(String codigo, String sistema, String nombre, int mesesGarantia) {
}
