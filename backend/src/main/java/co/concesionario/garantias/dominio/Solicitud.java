package co.concesionario.garantias.dominio;

import java.time.Instant;
import java.time.LocalDate;

public record Solicitud(long id, String clienteDocumento, String clienteNombre, String facturaNumero,
		LocalDate facturaFecha, String piezaReferencia, String piezaTipo, String piezaTipoNombre, long valor,
		String descripcionFalla,
		int mesesGarantia, LocalDate garantiaVence, Aprobador aprobador, EstadoSolicitud estado, String decididoPor,
		Instant decididoEn, String motivoRechazo, Instant creadoEn) {

	public String numero() {
		return "GAR-%04d".formatted(id);
	}

}
