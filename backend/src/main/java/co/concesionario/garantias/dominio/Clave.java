package co.concesionario.garantias.dominio;

import java.text.Normalizer;
import java.util.Locale;

/** Forma de comparar facturas y referencias: "FV-1023", "fv 1023" y "FV1023" son la misma. */
public final class Clave {

	private Clave() {
	}

	public static String de(String texto) {
		// NFKC unifica variantes de una misma letra. x{2212} es el signo menos, que Unicode no cuenta como guion.
		return Normalizer.normalize(texto, Normalizer.Form.NFKC)
			.replaceAll("[\\s\\p{Z}\\p{Cf}\\p{Pd}\\x{2212}]", "")
			.toUpperCase(Locale.ROOT);
	}

}
