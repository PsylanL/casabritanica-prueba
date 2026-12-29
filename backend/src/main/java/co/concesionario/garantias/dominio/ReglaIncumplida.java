package co.concesionario.garantias.dominio;

import java.util.Optional;

public class ReglaIncumplida extends RuntimeException {

	public enum Codigo {

		FECHA_FACTURA_FUTURA, GARANTIA_VENCIDA, PIEZA_YA_RECLAMADA, SOLICITUD_NO_EXISTE, APROBADOR_INCORRECTO,
		MOTIVO_REQUERIDO, SOLICITUD_YA_DECIDIDA, TIPO_DE_PIEZA_NO_EXISTE

	}

	private final Codigo codigo;

	private final transient Solicitud existente;

	public ReglaIncumplida(Codigo codigo, String mensaje) {
		this(codigo, mensaje, null);
	}

	public ReglaIncumplida(Codigo codigo, String mensaje, Solicitud existente) {
		super(mensaje);
		this.codigo = codigo;
		this.existente = existente;
	}

	public Codigo codigo() {
		return codigo;
	}

	/** La solicitud que ya reclamó la pieza, cuando la regla incumplida es la del duplicado. */
	public Optional<Solicitud> existente() {
		return Optional.ofNullable(existente);
	}

}
