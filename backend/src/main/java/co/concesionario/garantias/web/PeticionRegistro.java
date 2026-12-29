package co.concesionario.garantias.web;

import java.time.LocalDate;

import co.concesionario.garantias.dominio.NuevaSolicitud;
import co.concesionario.garantias.dominio.Texto;
import co.concesionario.garantias.dominio.TipoPieza;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

record PeticionRegistro(
		@NotBlank(message = "Escriba el documento del cliente.")
		@Size(max = 20, message = "Use máximo 20 caracteres.")
		@Pattern(regexp = "\\s*|[\\s.-]*[\\p{L}\\p{N}][\\p{L}\\p{N}\\s.-]*",
				message = "Use solo letras, números, puntos y guiones.")
		String clienteDocumento,

		@NotBlank(message = "Escriba el nombre del cliente.")
		@Size(max = 120, message = "Use máximo 120 caracteres.")
		String clienteNombre,

		@NotBlank(message = "Escriba el número de la factura.")
		@Size(max = 40, message = "Use máximo 40 caracteres.")
		@Pattern(regexp = CON_LETRA_O_NUMERO, message = "Debe tener al menos una letra o un número.")
		String facturaNumero,

		@NotNull(message = "Escriba la fecha de la factura.")
		LocalDate facturaFecha,

		@NotBlank(message = "Escriba la referencia de la pieza.")
		@Size(max = 60, message = "Use máximo 60 caracteres.")
		@Pattern(regexp = CON_LETRA_O_NUMERO, message = "Debe tener al menos una letra o un número.")
		String piezaReferencia,

		@NotNull(message = "Elija el tipo de pieza.")
		TipoPieza piezaTipo,

		@NotNull(message = "Escriba el valor de la pieza.")
		@Positive(message = "El valor debe ser mayor que cero.")
		@Max(value = VALOR_MAXIMO, message = "El valor es demasiado alto.")
		Long valor,

		@NotBlank(message = "Describa la falla.")
		@Size(max = 1000, message = "Use máximo 1000 caracteres.")
		String descripcionFalla) {

	static final long VALOR_MAXIMO = 999_999_999_999L;

	private static final String CON_LETRA_O_NUMERO = "(?s)\\s*|.*[\\p{L}\\p{N}].*";

	/** Se limpia antes de validar, para que un texto de blancos invisibles cuente como vacío. */
	PeticionRegistro {
		clienteDocumento = Texto.limpiar(clienteDocumento);
		clienteNombre = Texto.limpiar(clienteNombre);
		facturaNumero = Texto.limpiar(facturaNumero);
		piezaReferencia = Texto.limpiar(piezaReferencia);
		descripcionFalla = Texto.limpiar(descripcionFalla);
	}

	NuevaSolicitud aDominio() {
		return new NuevaSolicitud(clienteDocumento, clienteNombre, facturaNumero, facturaFecha, piezaReferencia,
				piezaTipo, valor, descripcionFalla);
	}

}
