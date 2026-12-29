package co.concesionario.garantias.dominio;

public enum Aprobador {

	JEFE_REPUESTOS("jefe de repuestos"), GERENCIA("gerencia");

	/** Valor máximo, en pesos e incluido, que puede aprobar el jefe de repuestos. */
	static final long TOPE_JEFE_REPUESTOS = 2_000_000;

	private final String nombre;

	Aprobador(String nombre) {
		this.nombre = nombre;
	}

	public static Aprobador paraValor(long valor) {
		return valor <= TOPE_JEFE_REPUESTOS ? JEFE_REPUESTOS : GERENCIA;
	}

	public String nombre() {
		return nombre;
	}

}
