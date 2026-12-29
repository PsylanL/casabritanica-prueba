package co.concesionario.garantias.dominio;

import java.util.regex.Pattern;

public final class Texto {

	private static final Pattern BLANCOS_EN_LOS_BORDES = Pattern
		.compile("^[\\s\\p{Z}\\p{Cf}]+|[\\s\\p{Z}\\p{Cf}]+$");

	private Texto() {
	}

	/** Quita el carácter nulo, que PostgreSQL no acepta, y los blancos de los bordes, incluso los invisibles. */
	public static String limpiar(String texto) {
		return texto == null ? null : BLANCOS_EN_LOS_BORDES.matcher(texto.replace("\0", "")).replaceAll("");
	}

}
