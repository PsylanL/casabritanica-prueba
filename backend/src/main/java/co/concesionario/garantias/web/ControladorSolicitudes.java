package co.concesionario.garantias.web;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import co.concesionario.garantias.aplicacion.ServicioSolicitudes;
import co.concesionario.garantias.datos.Filtro;
import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.Cobertura;
import co.concesionario.garantias.dominio.EstadoSolicitud;
import co.concesionario.garantias.dominio.Solicitud;
import co.concesionario.garantias.dominio.TipoPieza;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class ControladorSolicitudes {

	private final ServicioSolicitudes servicio;

	private final Clock reloj;

	ControladorSolicitudes(ServicioSolicitudes servicio, Clock reloj) {
		this.servicio = servicio;
		this.reloj = reloj;
	}

	@Operation(summary = "Lista el catálogo de tipos de pieza, con los meses de garantía de cada uno")
	@GetMapping("/tipos-pieza")
	List<TipoPieza> tiposDePieza() {
		return servicio.tiposDePieza();
	}

	@Operation(summary = "Calcula hasta cuándo cubre la garantía y quién debe aprobar, sin registrar nada")
	@GetMapping("/cobertura")
	RespuestaCobertura cobertura(@RequestParam LocalDate facturaFecha, @RequestParam String piezaTipo,
			@RequestParam(required = false) @Positive @Max(PeticionRegistro.VALOR_MAXIMO) Long valor) {
		Cobertura cobertura = servicio.consultarCobertura(facturaFecha, piezaTipo);
		return new RespuestaCobertura(cobertura.mesesGarantia(), cobertura.vence(), cobertura.vigente(),
				valor == null ? null : Aprobador.paraValor(valor));
	}

	@Operation(summary = "Registra una solicitud si la pieza está en garantía y no se ha reclamado")
	@PostMapping("/solicitudes")
	ResponseEntity<RespuestaSolicitud> registrar(@Valid @RequestBody PeticionRegistro peticion) {
		Solicitud solicitud = servicio.registrar(peticion.aDominio());
		return ResponseEntity.created(URI.create("/api/solicitudes/" + solicitud.id()))
			.body(RespuestaSolicitud.de(solicitud));
	}

	@Operation(summary = "Lista las solicitudes, de la más reciente a la más antigua")
	@GetMapping("/solicitudes")
	List<RespuestaSolicitud> listar(@RequestParam(required = false) EstadoSolicitud estado,
			@RequestParam(required = false) Aprobador aprobador, @RequestParam(required = false) String texto) {
		return servicio.listar(new Filtro(estado, aprobador, texto)).stream().map(RespuestaSolicitud::de).toList();
	}

	@Operation(summary = "Descarga el listado filtrado como CSV para Excel")
	@GetMapping("/solicitudes/exportar")
	ResponseEntity<byte[]> exportar(@RequestParam(required = false) EstadoSolicitud estado,
			@RequestParam(required = false) Aprobador aprobador, @RequestParam(required = false) String texto) {
		String csv = ExportadorCsv.exportar(servicio.listar(new Filtro(estado, aprobador, texto)), reloj.getZone());
		return ResponseEntity.ok()
			.contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
			.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"garantias.csv\"")
			.body(csv.getBytes(StandardCharsets.UTF_8));
	}

	@Operation(summary = "Consulta una solicitud")
	@GetMapping("/solicitudes/{id}")
	RespuestaSolicitud consultar(@PathVariable long id) {
		return RespuestaSolicitud.de(servicio.consultar(id));
	}

	@Operation(summary = "Aprueba o rechaza una solicitud pendiente")
	@PostMapping("/solicitudes/{id}/decision")
	RespuestaSolicitud decidir(@PathVariable long id, @Valid @RequestBody PeticionDecision peticion) {
		return RespuestaSolicitud.de(switch (peticion.accion()) {
			case APROBAR -> servicio.aprobar(id, peticion.rol(), peticion.nombre());
			case RECHAZAR -> servicio.rechazar(id, peticion.rol(), peticion.nombre(), peticion.motivo());
		});
	}

}
