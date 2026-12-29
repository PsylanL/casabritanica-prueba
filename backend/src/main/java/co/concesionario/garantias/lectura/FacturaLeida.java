package co.concesionario.garantias.lectura;

import java.time.LocalDate;
import java.util.List;

/** Lo que se alcanzó a leer de una factura. Cualquier dato puede ser null, y una persona lo revisa. */
public record FacturaLeida(String clienteDocumento, String clienteNombre, String facturaNumero,
		LocalDate facturaFecha, List<PiezaLeida> piezas) {

	/** El tipo es un código del catálogo, o null si no se reconoció. */
	public record PiezaLeida(String referencia, String descripcion, Long valor, String tipo) {
	}

}
