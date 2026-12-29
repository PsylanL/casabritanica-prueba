package co.concesionario.garantias.lectura;

public class LecturaFallida extends RuntimeException {

	public enum Motivo {

		LECTURA_NO_DISPONIBLE("La lectura de facturas no está activada."),
		ARCHIVO_NO_ADMITIDO("Use una foto JPG, PNG o WebP, o un PDF."),
		FACTURA_ILEGIBLE("No se pudieron leer los datos. Pruebe con otra foto o llénelos a mano."),
		LECTOR_SIN_RESPUESTA("El servicio de lectura no respondió. Llene los datos a mano o intente más tarde.");

		private final String mensaje;

		Motivo(String mensaje) {
			this.mensaje = mensaje;
		}

	}

	private final Motivo motivo;

	public LecturaFallida(Motivo motivo) {
		this(motivo, null);
	}

	public LecturaFallida(Motivo motivo, Throwable causa) {
		super(motivo.mensaje, causa);
		this.motivo = motivo;
	}

	public Motivo motivo() {
		return motivo;
	}

}
