package co.concesionario.garantias.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ReglasTest {

	@ParameterizedTest(name = "{0} facturada el {1}, reclamada el {2}: vigente = {3}")
	@CsvSource({
			"OTRA,    2025-12-28, 2026-12-28, true",
			"OTRA,    2025-12-27, 2026-12-28, false",
			"BATERIA, 2026-06-28, 2026-12-28, true",
			"BATERIA, 2026-06-27, 2026-12-28, false",
			"OTRA,    2026-12-28, 2026-12-28, true" })
	void elDiaDelVencimientoTodaviaEstaCubierto(TipoPieza tipo, LocalDate factura, LocalDate hoy, boolean vigente) {
		assertThat(Cobertura.calcular(factura, tipo, hoy).vigente()).isEqualTo(vigente);
	}

	@ParameterizedTest(name = "{0} facturada el {1} vence el {2}")
	@CsvSource({
			"BATERIA, 2026-08-31, 2027-02-28",
			"BATERIA, 2027-08-31, 2028-02-29",
			"OTRA,    2028-02-29, 2029-02-28" })
	void siElMesEsMasCortoVenceElUltimoDia(TipoPieza tipo, LocalDate factura, LocalDate vence) {
		assertThat(Cobertura.calcular(factura, tipo, factura).vence()).isEqualTo(vence);
	}

	@ParameterizedTest(name = "{0} pesos: {1}")
	@CsvSource({ "1, JEFE_REPUESTOS", "2000000, JEFE_REPUESTOS", "2000001, GERENCIA" })
	void elTopeDelJefeDeRepuestosEstaIncluido(long valor, Aprobador esperado) {
		assertThat(Aprobador.paraValor(valor)).isEqualTo(esperado);
	}

	@Test
	void laClaveIgnoraMayusculasEspaciosYGuiones() {
		assertThat(Clave.de(" fv 1023 ")).isEqualTo(Clave.de("FV-1023")).isEqualTo("FV1023");
	}

	@ParameterizedTest(name = "U+{0} se ignora")
	@ValueSource(strings = { "00A0", "200B", "2011", "2013", "2014", "2212" })
	void laClaveIgnoraBlancosInvisiblesYOtrosGuiones(String codigo) {
		assertThat(Clave.de("FV" + Character.toString(Integer.parseInt(codigo, 16)) + "1023")).isEqualTo("FV1023");
	}

	@Test
	void laClaveConservaLosCerosALaIzquierda() {
		assertThat(Clave.de("FV-0123")).isNotEqualTo(Clave.de("FV-123"));
	}

}
