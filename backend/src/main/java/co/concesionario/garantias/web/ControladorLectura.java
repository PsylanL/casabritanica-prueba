package co.concesionario.garantias.web;

import java.io.IOException;

import co.concesionario.garantias.aplicacion.ServicioSolicitudes;
import co.concesionario.garantias.lectura.FacturaLeida;
import co.concesionario.garantias.lectura.LectorGemini;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/lectura-facturas")
class ControladorLectura {

	record Disponibilidad(boolean disponible) {
	}

	private final LectorGemini lector;

	private final ServicioSolicitudes servicio;

	ControladorLectura(LectorGemini lector, ServicioSolicitudes servicio) {
		this.lector = lector;
		this.servicio = servicio;
	}

	@Operation(summary = "Dice si la lectura de facturas está activada")
	@GetMapping
	Disponibilidad disponibilidad() {
		return new Disponibilidad(lector.disponible());
	}

	@Operation(summary = "Propone los datos del formulario a partir de una foto o PDF, sin registrar ni guardar nada")
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	FacturaLeida leer(@RequestPart MultipartFile archivo) throws IOException {
		return lector.leer(archivo.getBytes(), servicio.tiposDePieza());
	}

}
