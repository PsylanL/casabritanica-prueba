package co.concesionario.garantias.dominio;

import java.util.Locale;

/** Forma de comparar facturas y referencias: "FV-1023", "fv 1023" y "FV1023" son la misma. */
public final class Clave {

	private Clave() {
	}

	public static String de(String texto) {
		return texto.replaceAll("[\\s\\p{Z}\\p{Pd}]", "").toUpperCase(Locale.ROOT);
	}

}
