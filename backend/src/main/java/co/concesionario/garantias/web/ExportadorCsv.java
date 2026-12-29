package co.concesionario.garantias.web;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import co.concesionario.garantias.dominio.Solicitud;

/** CSV para Excel en español: separador punto y coma, y BOM para que las tildes se lean bien. */
final class ExportadorCsv {

	private static final char BOM = 0xFEFF;

	private static final List<String> ENCABEZADO = List.of("Caso", "Estado", "Aprobador", "Documento", "Cliente",
			"Factura", "Fecha factura", "Referencia", "Tipo", "Valor", "Garantía vence", "Falla", "Registrada",
			"Decidida por", "Decidida", "Motivo de rechazo");

	private ExportadorCsv() {
	}

	static String exportar(List<Solicitud> solicitudes, ZoneId zona) {
		DateTimeFormatter fechaHora = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zona);
		Stream<String> filas = solicitudes.stream()
			.map(s -> fila(Stream.of(s.numero(), s.estado(), s.aprobador(), s.clienteDocumento(), s.clienteNombre(),
					s.facturaNumero(), s.facturaFecha(), s.piezaReferencia(), s.piezaTipoNombre(), s.valor(),
					s.garantiaVence(), s.descripcionFalla(), fechaHora.format(s.creadoEn()),
					vacioSiNulo(s.decididoPor()), s.decididoEn() == null ? "" : fechaHora.format(s.decididoEn()),
					vacioSiNulo(s.motivoRechazo()))));
		return BOM + Stream.concat(Stream.of(fila(ENCABEZADO.stream())), filas).collect(Collectors.joining());
	}

	private static String fila(Stream<?> celdas) {
		return celdas.map(celda -> celda(celda.toString())).collect(Collectors.joining(";", "", "\r\n"));
	}

	private static String celda(String texto) {
		// Excel ejecuta como fórmula lo que empieza así. El apóstrofo hace que lo muestre como texto.
		String seguro = texto.matches("(?s)[=+\\-@\\t\\r].*") ? "'" + texto : texto;
		return '"' + seguro.replace("\"", "\"\"") + '"';
	}

	private static String vacioSiNulo(String texto) {
		return texto == null ? "" : texto;
	}

}
