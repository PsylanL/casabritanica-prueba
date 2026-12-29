package co.concesionario.garantias.dominio;

public final class Texto {

	private Texto() {
	}

	/** Quita espacios sobrantes y el carácter nulo, que PostgreSQL no acepta. */
	public static String limpiar(String texto) {
		return texto.replace("\0", "").strip();
	}

}
