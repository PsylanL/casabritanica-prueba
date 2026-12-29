package co.concesionario.garantias.dominio;

import java.time.LocalDate;

public record NuevaSolicitud(String clienteDocumento, String clienteNombre, String facturaNumero,
		LocalDate facturaFecha, String piezaReferencia, TipoPieza piezaTipo, long valor, String descripcionFalla) {

	public NuevaSolicitud {
		clienteDocumento = clienteDocumento.replaceAll("[.\\s]", "");
	}

}
