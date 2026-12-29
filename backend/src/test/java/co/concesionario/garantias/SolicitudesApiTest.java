package co.concesionario.garantias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsInRelativeOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import javax.sql.DataSource;

import co.concesionario.garantias.aplicacion.ServicioSolicitudes;
import co.concesionario.garantias.datos.Filtro;
import co.concesionario.garantias.datos.RepositorioSolicitudes;
import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.Cobertura;
import co.concesionario.garantias.dominio.NuevaSolicitud;
import co.concesionario.garantias.dominio.ReglaIncumplida;
import co.concesionario.garantias.dominio.ReglaIncumplida.Codigo;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "garantias.gemini.clave=")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SolicitudesApiTest {

	@TestConfiguration
	static class RelojFijo {

		/** 28 de diciembre, 10:30 p. m. en Bogotá. En UTC ya es 29. */
		@Bean
		@Primary
		Clock relojDePrueba() {
			return Clock.fixed(Instant.parse("2026-12-29T03:30:00Z"), ZoneId.of("America/Bogota"));
		}

	}

	@Autowired
	MockMvc mvc;

	@Autowired
	ServicioSolicitudes servicio;

	@Autowired
	RepositorioSolicitudes repositorio;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	DataSource datos;

	@BeforeEach
	void vaciarTabla() {
		jdbc.sql("TRUNCATE solicitud RESTART IDENTITY").update();
	}

	@Test
	void registraConSuVencimientoYSuAprobador() throws Exception {
		registrar("FV-1", "2026-03-15", "AMO-1", "OTRA", "2000001").andExpect(status().isCreated())
			.andExpect(jsonPath("$.numero").value("GAR-0001"))
			.andExpect(jsonPath("$.estado").value("PENDIENTE"))
			.andExpect(jsonPath("$.piezaTipo").value("OTRA"))
			.andExpect(jsonPath("$.piezaTipoNombre").value("Otra pieza"))
			.andExpect(jsonPath("$.garantiaVence").value("2027-03-15"))
			.andExpect(jsonPath("$.aprobador").value("GERENCIA"));
	}

	@ParameterizedTest(name = "{0} del {1}: {2}")
	@CsvSource({
			"OTRA,    2025-12-28, 201",
			"OTRA,    2025-12-27, 422",
			"BATERIA, 2026-06-28, 201",
			"BATERIA, 2026-06-27, 422",
			"BATERIA_AUXILIAR, 2026-06-27, 422",
			"ALTERNADOR, 2025-12-28, 201",
			"OTRA,    2026-12-28, 201",
			"OTRA,    2026-12-29, 422" })
	void usaLaFechaDeColombiaParaDecidirSiHayGarantia(String tipo, String fecha, int estado) throws Exception {
		registrar("FV-1", fecha, "P-1", tipo, "100000").andExpect(status().is(estado));
	}

	@Test
	void explicaCuandoVencioLaGarantia() throws Exception {
		registrar("FV-1", "2025-01-10", "P-1", "OTRA", "100000").andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.codigo").value("GARANTIA_VENCIDA"))
			.andExpect(jsonPath("$.detail").value("La garantía de 12 meses venció el 10/01/2026."));
	}

	@Test
	void soloLasBateriasTienenSeisMesesYOtraPiezaVaAlFinal() throws Exception {
		mvc.perform(get("/api/tipos-pieza"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.mesesGarantia == 6)].codigo",
					containsInAnyOrder("BATERIA", "BATERIA_AUXILIAR", "BATERIA_ALTO_VOLTAJE")))
			.andExpect(jsonPath("$[?(@.mesesGarantia != 6 && @.mesesGarantia != 12)]", hasSize(0)))
			.andExpect(jsonPath("$[0].sistema").value("Aire acondicionado"))
			.andExpect(jsonPath("$[0].nombre").value("Compresor de aire acondicionado"))
			.andExpect(jsonPath("$[?(@.sistema == 'Motor')].nombre", containsInRelativeOrder("Árbol de levas", "Bomba de aceite", "Válvulas de motor")))
			.andExpect(jsonPath("$[-1].codigo").value("OTRA"));
	}

	@Test
	void unTipoDePiezaQueNoEstaEnElCatalogoDa400() throws Exception {
		registrar("FV-1", "2026-10-01", "P-1", "INVENTADO", "100000").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.codigo").value("TIPO_DE_PIEZA_NO_EXISTE"))
			.andExpect(jsonPath("$.detail").value("Elija un tipo de pieza de la lista."));
		mvc.perform(get("/api/cobertura?facturaFecha=2026-10-01&piezaTipo=INVENTADO"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.codigo").value("TIPO_DE_PIEZA_NO_EXISTE"));
		registrar("FV-1", "2026-10-01", "P-1", " ", "100000").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errores.piezaTipo").value("Elija el tipo de pieza."));
	}

	@Test
	void elDuplicadoSeñalaElCasoExistenteYNoGastaNumero() throws Exception {
		registrar("FV-1023", "2026-10-01", "AMO-4410", "OTRA", "100000").andExpect(status().isCreated());
		registrar("fv 1023", "2026-10-01", "amo4410", "OTRA", "100000").andExpect(status().isConflict())
			.andExpect(jsonPath("$.codigo").value("PIEZA_YA_RECLAMADA"))
			.andExpect(jsonPath("$.solicitudExistente.numero").value("GAR-0001"));
		registrar("FV-1023", "2026-10-01", "OTRA-PIEZA", "OTRA", "100000").andExpect(status().isCreated())
			.andExpect(jsonPath("$.numero").value("GAR-0002"));
	}

	@Test
	void unaSolicitudRechazadaTambienBloqueaElDuplicado() throws Exception {
		registrar("FV-1", "2026-10-01", "P-1", "OTRA", "100000");
		decidir(1, "RECHAZAR", "JEFE_REPUESTOS", "Golpe externo").andExpect(status().isOk());
		registrar("FV-1", "2026-10-01", "P-1", "OTRA", "100000").andExpect(status().isConflict());
	}

	@ParameterizedTest(name = "valor {0}")
	@CsvSource({ "0", "-5", "2000000.99", "null", "'\"abc\"'" })
	void rechazaValoresInvalidos(String valor) throws Exception {
		registrar("FV-1", "2026-10-01", "P-1", "OTRA", valor).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
	}

	@Test
	void señalaCadaCampoQueFalta() throws Exception {
		mvc.perform(post("/api/solicitudes").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errores.length()").value(8));
	}

	@Test
	void soloDecideElAprobadorQueCorresponde() throws Exception {
		registrar("FV-1", "2026-10-01", "P-1", "OTRA", "5000000");
		decidir(1, "APROBAR", "JEFE_REPUESTOS", null).andExpect(status().isForbidden())
			.andExpect(jsonPath("$.detail").value("Esta solicitud la debe decidir: gerencia."));
		decidir(1, "APROBAR", "GERENCIA", null).andExpect(status().isOk())
			.andExpect(jsonPath("$.estado").value("APROBADA"))
			.andExpect(jsonPath("$.piezaTipoNombre").value("Otra pieza"))
			.andExpect(jsonPath("$.decididoPor").value("Ana Torres"));
	}

	@Test
	void unaDecisionNoSePuedeCambiar() throws Exception {
		registrar("FV-1", "2026-10-01", "P-1", "OTRA", "100000");
		decidir(1, "APROBAR", "JEFE_REPUESTOS", null).andExpect(status().isOk());
		decidir(1, "RECHAZAR", "JEFE_REPUESTOS", "Me arrepentí").andExpect(status().isConflict())
			.andExpect(jsonPath("$.codigo").value("SOLICITUD_YA_DECIDIDA"));
	}

	@Test
	void rechazarExigeMotivo() throws Exception {
		registrar("FV-1", "2026-10-01", "P-1", "OTRA", "100000");
		decidir(1, "RECHAZAR", "JEFE_REPUESTOS", "  ").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.codigo").value("MOTIVO_REQUERIDO"));
	}

	@Test
	void decidirUnCasoInexistenteDa404() throws Exception {
		decidir(99, "APROBAR", "GERENCIA", null).andExpect(status().isNotFound());
	}

	@Test
	void filtraPorEstadoAprobadorYTexto() throws Exception {
		registrar("FV-1", "2026-10-01", "AMO-10", "OTRA", "100000");
		registrar("FV-2", "2026-10-01", "BAT-20", "BATERIA", "5000000");
		registrar("FV-3", "2026-10-01", "TUR-30", "OTRA", "300000");
		decidir(1, "APROBAR", "JEFE_REPUESTOS", null);

		listar("").andExpect(jsonPath("$[*].numero", contains("GAR-0003", "GAR-0002", "GAR-0001")));
		listar("?estado=APROBADA").andExpect(jsonPath("$[*].numero", contains("GAR-0001")));
		listar("?estado=PENDIENTE&aprobador=GERENCIA").andExpect(jsonPath("$[*].numero", contains("GAR-0002")));
		listar("?texto=gar-0003").andExpect(jsonPath("$[*].numero", contains("GAR-0003")));
		listar("?texto=bat 20").andExpect(jsonPath("$[*].numero", contains("GAR-0002")));
		listar("?texto=1.020.456").andExpect(jsonPath("$", hasSize(3)));
		listar("?texto=ríos").andExpect(jsonPath("$", hasSize(3)));
		listar("?texto=RIOS").andExpect(jsonPath("$", hasSize(3)));
		listar("?texto=bateria").andExpect(jsonPath("$[*].numero", contains("GAR-0002")));
		listar("?texto=Otra pieza").andExpect(jsonPath("$[*].piezaTipoNombre", contains("Otra pieza", "Otra pieza")));
		listar("?texto=%").andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/solicitudes?estado=INVENTADO")).andExpect(status().isBadRequest());
	}

	@Test
	void anticipaVencimientoYAprobador() throws Exception {
		mvc.perform(get("/api/cobertura?facturaFecha=2026-10-01&piezaTipo=BATERIA&valor=2000001"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.vence").value("2027-04-01"))
			.andExpect(jsonPath("$.vigente").value(true))
			.andExpect(jsonPath("$.aprobador").value("GERENCIA"));
		mvc.perform(get("/api/cobertura?facturaFecha=2026-10-01&piezaTipo=OTRA"))
			.andExpect(jsonPath("$.aprobador").value(nullValue()));
	}

	@ParameterizedTest(name = "valor {0}")
	@ValueSource(strings = { "0", "-500", "1000000000000" })
	void anticiparTambienRechazaValoresInvalidos(String valor) throws Exception {
		mvc.perform(get("/api/cobertura?facturaFecha=2026-10-01&piezaTipo=OTRA").param("valor", valor))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
	}

	@Test
	void losErroresDeSpringTambienTienenCodigo() throws Exception {
		mvc.perform(get("/api/cobertura?piezaTipo=OTRA"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
		mvc.perform(get("/api/no-existe"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.codigo").value("RUTA_NO_EXISTE"));
		mvc.perform(post("/api/solicitudes").contentType(MediaType.TEXT_PLAIN).content("hola"))
			.andExpect(status().isUnsupportedMediaType())
			.andExpect(jsonPath("$.codigo").value("FORMATO_NO_ADMITIDO"));
	}

	@Test
	void sinClaveLaLecturaDeFacturasQuedaDesactivada() throws Exception {
		mvc.perform(get("/api/lectura-facturas")).andExpect(jsonPath("$.disponible").value(false));
		mvc.perform(multipart("/api/lectura-facturas").file("archivo", new byte[] { 1 }))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.codigo").value("LECTURA_NO_DISPONIBLE"));
	}

	@Test
	void elCsvAbreEnExcelYNoEjecutaFormulas() throws Exception {
		servicio.registrar(new NuevaSolicitud("1", "=HYPERLINK(\"http://malo\")", "FV-1", LocalDate.of(2026, 10, 1),
				"P-1", "OTRA", 100, "Fuga; ruido"));
		String csv = new String(mvc.perform(get("/api/solicitudes/exportar"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsByteArray(), StandardCharsets.UTF_8);
		assertThat(csv.charAt(0)).isEqualTo((char) 0xFEFF);
		assertThat(csv).contains("\"Garantía vence\"")
			.contains("\"Otra pieza\"")
			.contains("\"'=HYPERLINK(\"\"http://malo\"\")\"")
			.contains("\"Fuga; ruido\"")
			.contains("\"2026-12-28 22:30\"");
	}

	@Test
	void unNombreDeBlancosInvisiblesCuentaComoVacio() throws Exception {
		registrar("FV-1", "2026-10-01", "P-1", "OTRA", "100000");
		String cuerpo = """
				{"accion": "APROBAR", "rol": "JEFE_REPUESTOS", "nombre": "%s"}
				""";
		for (int blanco : new int[] { 0x2003, 0x00A0, 0x200B }) {
			mvc.perform(post("/api/solicitudes/1/decision").contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo.formatted(Character.toString(blanco))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.nombre").value("Escriba su nombre."));
		}
	}

	/** Migra un esquema aparte hasta V1, guarda filas con los dos tipos de entonces y termina la migración. */
	@Test
	void lasSolicitudesAnterioresAlCatalogoSiguenSiendoValidas() {
		jdbc.sql("DROP SCHEMA IF EXISTS anterior CASCADE").update();
		Flyway.configure().dataSource(datos).schemas("anterior").target("1").load().migrate();
		for (String tipo : List.of("OTRA", "BATERIA")) {
			jdbc.sql("""
					INSERT INTO anterior.solicitud (cliente_documento, cliente_nombre, factura_numero, factura_clave,
					    factura_fecha, pieza_referencia, pieza_clave, pieza_tipo, valor, descripcion_falla,
					    meses_garantia, garantia_vence, aprobador, creado_en)
					VALUES ('1', 'Marta Ríos', 'FV-1', 'FV1', '2026-10-01', :tipo, :tipo, :tipo, 100, 'Falla', 12,
					    '2027-10-01', 'JEFE_REPUESTOS', now())
					""").param("tipo", tipo).update();
		}
		Flyway.configure().dataSource(datos).schemas("anterior").load().migrate();
		assertThat(jdbc.sql("""
					SELECT t.nombre FROM anterior.solicitud s JOIN anterior.tipo_pieza t ON t.codigo = s.pieza_tipo
					ORDER BY s.id
					""").query(String.class).list())
			.containsExactly("Otra pieza", "Batería de arranque");
		jdbc.sql("DROP SCHEMA anterior CASCADE").update();
	}

	@Test
	void laBusquedaIgnoraLaEñeYLasTildes() throws Exception {
		servicio.registrar(new NuevaSolicitud("1", "Jorge Peña Ríos", "FV-1", LocalDate.of(2026, 10, 1), "P-1", "BATERIA",
				100, "Falla"));
		for (String texto : List.of("pena", "PEÑA", "rios", "bateria de")) {
			mvc.perform(get("/api/solicitudes").param("texto", texto)).andExpect(jsonPath("$", hasSize(1)));
		}
	}

	/** Va directo al repositorio para no depender de que dos hilos coincidan. */
	@Test
	void laBaseDeDatosImpideElDuplicadoAunqueNadieConsulteAntes() {
		NuevaSolicitud nueva = new NuevaSolicitud("1", "Marta Ríos", "FV-1", LocalDate.of(2026, 10, 1), "P-1",
				"OTRA", 100, "Falla");
		Cobertura cobertura = new Cobertura(12, LocalDate.of(2027, 10, 1), true);
		assertThat(repositorio.insertar(nueva, cobertura, Aprobador.JEFE_REPUESTOS, Instant.EPOCH)).isPresent();
		assertThat(repositorio.insertar(nueva, cobertura, Aprobador.JEFE_REPUESTOS, Instant.EPOCH)).isEmpty();
	}

	@Test
	void dosRegistrosSimultaneosDejanUnaSolaSolicitud() throws Exception {
		List<Object> resultados = aLaVez(() -> servicio.registrar(new NuevaSolicitud("1", "Marta Ríos", "FV-1",
				LocalDate.of(2026, 10, 1), "P-1", "OTRA", 100, "Falla")));
		assertThat(resultados).filteredOn(r -> r == Codigo.PIEZA_YA_RECLAMADA).hasSize(resultados.size() - 1);
		assertThat(servicio.listar(new Filtro(null, null, null))).hasSize(1);
	}

	@Test
	void dosDecisionesSimultaneasDejanUnaSola() throws Exception {
		registrar("FV-1", "2026-10-01", "P-1", "OTRA", "100000");
		List<Object> resultados = aLaVez(() -> servicio.aprobar(1, Aprobador.JEFE_REPUESTOS, "Carlos"));
		assertThat(resultados).filteredOn(r -> r == Codigo.SOLICITUD_YA_DECIDIDA).hasSize(resultados.size() - 1);
	}

	/** Ejecuta la acción en 8 hilos y devuelve cada resultado, o el código de la regla que la impidió. */
	private static List<Object> aLaVez(Callable<Object> accion) throws Exception {
		try (ExecutorService hilos = Executors.newFixedThreadPool(8)) {
			List<Callable<Object>> tareas = new ArrayList<>();
			for (int i = 0; i < 8; i++) {
				tareas.add(() -> {
					try {
						return accion.call();
					}
					catch (ReglaIncumplida e) {
						return e.codigo();
					}
				});
			}
			List<Object> resultados = new ArrayList<>();
			for (Future<Object> futuro : hilos.invokeAll(tareas)) {
				resultados.add(futuro.get());
			}
			return resultados;
		}
	}

	private ResultActions registrar(String factura, String fecha, String referencia, String tipo, String valor)
			throws Exception {
		return mvc.perform(post("/api/solicitudes").contentType(MediaType.APPLICATION_JSON).content("""
				{"clienteDocumento": "1.020.456.789", "clienteNombre": "Marta Ríos", "facturaNumero": "%s",
				 "facturaFecha": "%s", "piezaReferencia": "%s", "piezaTipo": "%s", "valor": %s,
				 "descripcionFalla": "Pierde aceite"}
				""".formatted(factura, fecha, referencia, tipo, valor)));
	}

	private ResultActions decidir(long id, String accion, String rol, String motivo) throws Exception {
		return mvc.perform(post("/api/solicitudes/{id}/decision", id).contentType(MediaType.APPLICATION_JSON).content("""
				{"accion": "%s", "rol": "%s", "nombre": "Ana Torres", "motivo": %s}
				""".formatted(accion, rol, motivo == null ? "null" : '"' + motivo + '"')));
	}

	private ResultActions listar(String consulta) throws Exception {
		String texto = consulta.startsWith("?texto=") ? consulta.substring(7) : null;
		return mvc.perform(texto == null ? get("/api/solicitudes" + consulta)
				: get("/api/solicitudes").param("texto", texto)).andExpect(status().isOk());
	}

}
