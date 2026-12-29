package co.concesionario.garantias.dominio;

import java.time.LocalDate;

/** Garantía de una pieza en una fecha dada. El día del vencimiento todavía está cubierto. */
public record Cobertura(int mesesGarantia, LocalDate vence, boolean vigente) {

	public static Cobertura calcular(LocalDate fechaFactura, TipoPieza tipo, LocalDate hoy) {
		// plusMonths ajusta el fin de mes: 31 de agosto + 6 meses es el último día de febrero.
		LocalDate vence = fechaFactura.plusMonths(tipo.mesesGarantia());
		return new Cobertura(tipo.mesesGarantia(), vence, !hoy.isAfter(vence));
	}

}
