package co.concesionario.garantias.lectura;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import co.concesionario.garantias.dominio.TipoPieza;
import co.concesionario.garantias.lectura.FacturaLeida.PiezaLeida;
import co.concesionario.garantias.lectura.LecturaFallida.Motivo;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Usa un servidor local que responde como Gemini, así que no gasta cuota ni necesita clave. */
class LectorGeminiTest {

	private static final byte[] PDF = "%PDF-1.7 factura".getBytes(StandardCharsets.ISO_8859_1);

	private static final List<TipoPieza> CATALOGO = List.of(
			new TipoPieza("BATERIA", "Baterías", "Batería de arranque", 6),
			new TipoPieza("AMORTIGUADOR", "Suspensión", "Amortiguador", 12),
			new TipoPieza("OTRA", "Otras", "Otra pieza", 12));

	private final JsonMapper json = new JsonMapper();

	private HttpServer servidor;

	private int estado = 200;

	private String respuesta;

	private String claveRecibida;

	private JsonNode peticion;

	@BeforeEach
	void iniciarServidor() throws IOException {
		servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		servidor.createContext("/v1beta/interactions", intercambio -> {
			claveRecibida = intercambio.getRequestHeaders().getFirst("x-goog-api-key");
			peticion = json.readTree(intercambio.getRequestBody().readAllBytes());
			byte[] cuerpo = respuesta.getBytes(StandardCharsets.UTF_8);
			intercambio.sendResponseHeaders(estado, cuerpo.length);
			intercambio.getResponseBody().write(cuerpo);
			intercambio.close();
		});
		servidor.start();
	}

	@AfterEach
	void detenerServidor() {
		servidor.stop(0);
	}

	@Test
	void leeLosDatosYLasPiezas() {
		responder("""
				{"clienteDocumento": " 71234567 ", "clienteNombre": "Julián Restrepo", "facturaNumero": "FV-3310",
				 "facturaFecha": "2026-11-20", "piezas": [
				  {"referencia": "BAT-12V70", "descripcion": "Batería 12V", "valor": 590000, "tipo": "BATERIA"},
				  {"referencia": "AMO-5520", "descripcion": null, "valor": 640000, "tipo": null}]}
				""");
		assertThat(lector("clave").leer(PDF, CATALOGO)).isEqualTo(new FacturaLeida("71234567", "Julián Restrepo", "FV-3310",
				LocalDate.of(2026, 11, 20), List.of(new PiezaLeida("BAT-12V70", "Batería 12V", 590_000L, "BATERIA"),
						new PiezaLeida("AMO-5520", null, 640_000L, null))));
	}

	@Test
	void pideQueLaFacturaNoSeGuarde() {
		responder("{\"facturaNumero\": \"FV-1\"}");
		lector("clave").leer(PDF, CATALOGO);
		assertThat(claveRecibida).isEqualTo("clave");
		assertThat(peticion.get("store").asBoolean(true)).isFalse();
		assertThat(peticion.get("input").get(0).get("mime_type").asString()).isEqualTo("application/pdf");
	}

	@Test
	void enviaElCatalogoEnLasInstruccionesYNoEnElEsquema() {
		responder("{\"facturaNumero\": \"FV-1\"}");
		lector("clave").leer(PDF, CATALOGO);
		assertThat(peticion.get("system_instruction").asString())
			.endsWith("BATERIA: Batería de arranque\nAMORTIGUADOR: Amortiguador\nOTRA: Otra pieza");
		JsonNode tipo = peticion.at("/response_format/schema/properties/piezas/items/properties/tipo");
		assertThat(tipo.has("type")).isTrue();
		assertThat(tipo.has("enum")).isFalse();
	}

	@Test
	void unTipoInventadoQuedaEnNull() {
		responder("""
				{"facturaNumero": "FV-1", "piezas": [
				  {"referencia": "P-1", "tipo": "RUEDA_DE_REPUESTO"},
				  {"referencia": "P-2", "tipo": " AMORTIGUADOR "},
				  {"referencia": "P-3", "tipo": "Amortiguador"}]}
				""");
		assertThat(lector("clave").leer(PDF, CATALOGO).piezas()).extracting(PiezaLeida::tipo)
			.containsExactly(null, "AMORTIGUADOR", null);
	}

	@Test
	void descartaLosDatosQueNoTienenSentido() {
		responder("""
				{"clienteNombre": "  ", "facturaNumero": "FV-1", "facturaFecha": "20 de noviembre",
				 "piezas": [{"referencia": "P-1", "valor": -5}, {"referencia": null, "descripcion": " "}]}
				""");
		assertThat(lector("clave").leer(PDF, CATALOGO)).isEqualTo(new FacturaLeida(null, null, "FV-1", null,
				List.of(new PiezaLeida("P-1", null, null, null))));
	}

	@Test
	void avisaSiNoSePudoLeer() {
		responder("{\"piezas\": []}");
		falla(lector("clave"), PDF, Motivo.FACTURA_ILEGIBLE);
		respuesta = "{\"status\": \"incomplete\", \"steps\": []}";
		falla(lector("clave"), PDF, Motivo.FACTURA_ILEGIBLE);
		responder("esto no es JSON");
		falla(lector("clave"), PDF, Motivo.FACTURA_ILEGIBLE);
		responder("null");
		falla(lector("clave"), PDF, Motivo.FACTURA_ILEGIBLE);
		respuesta = "null";
		falla(lector("clave"), PDF, Motivo.FACTURA_ILEGIBLE);
	}

	@Test
	void avisaSiElServicioFalla() {
		estado = 429;
		respuesta = "{}";
		falla(lector("clave"), PDF, Motivo.LECTOR_SIN_RESPUESTA);
	}

	@Test
	void noEnviaNadaSinClaveNiConOtroTipoDeArchivo() {
		falla(lector(" "), PDF, Motivo.LECTURA_NO_DISPONIBLE);
		falla(lector("clave"), "<html>".getBytes(StandardCharsets.UTF_8), Motivo.ARCHIVO_NO_ADMITIDO);
		assertThat(peticion).isNull();
	}

	private LectorGemini lector(String clave) {
		return new LectorGemini("http://127.0.0.1:" + servidor.getAddress().getPort(), clave, "gemini-helium", json);
	}

	private void responder(String texto) {
		respuesta = json.writeValueAsString(Map.of("status", "completed", "steps",
				List.of(Map.of("type", "thought"),
						Map.of("type", "model_output", "content", List.of(Map.of("type", "text", "text", texto))))));
	}

	private static void falla(LectorGemini lector, byte[] archivo, Motivo motivo) {
		assertThatThrownBy(() -> lector.leer(archivo, CATALOGO)).isInstanceOfSatisfying(LecturaFallida.class,
				e -> assertThat(e.motivo()).isEqualTo(motivo));
	}

}
