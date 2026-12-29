package co.concesionario.garantias.web;

import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.Texto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record PeticionDecision(
		@NotNull(message = "Elija si aprueba o rechaza.")
		Accion accion,

		@NotNull(message = "Elija su cargo.")
		Aprobador rol,

		@NotBlank(message = "Escriba su nombre.")
		@Size(max = 120, message = "Use máximo 120 caracteres.")
		String nombre,

		@Size(max = 1000, message = "Use máximo 1000 caracteres.")
		String motivo) {

	PeticionDecision {
		nombre = Texto.limpiar(nombre);
		motivo = Texto.limpiar(motivo);
	}

	enum Accion {

		APROBAR, RECHAZAR

	}

}
