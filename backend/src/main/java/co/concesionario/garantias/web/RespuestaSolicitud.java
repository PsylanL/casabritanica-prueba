package co.concesionario.garantias.web;

import java.time.Instant;
import java.time.LocalDate;

import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.EstadoSolicitud;
import co.concesionario.garantias.dominio.Solicitud;
import co.concesionario.garantias.dominio.TipoPieza;

record RespuestaSolicitud(long id, String numero, String clienteDocumento, String clienteNombre, String facturaNumero,
		LocalDate facturaFecha, String piezaReferencia, TipoPieza piezaTipo, long valor, String descripcionFalla,
		int mesesGarantia, LocalDate garantiaVence, Aprobador aprobador, EstadoSolicitud estado, String decididoPor,
		Instant decididoEn, String motivoRechazo, Instant creadoEn) {

	static RespuestaSolicitud de(Solicitud s) {
		return new RespuestaSolicitud(s.id(), s.numero(), s.clienteDocumento(), s.clienteNombre(), s.facturaNumero(),
				s.facturaFecha(), s.piezaReferencia(), s.piezaTipo(), s.valor(), s.descripcionFalla(),
				s.mesesGarantia(), s.garantiaVence(), s.aprobador(), s.estado(), s.decididoPor(), s.decididoEn(),
				s.motivoRechazo(), s.creadoEn());
	}

}
