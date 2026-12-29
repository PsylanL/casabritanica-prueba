package co.concesionario.garantias.web;

import java.util.LinkedHashMap;
import java.util.Map;

import co.concesionario.garantias.dominio.ReglaIncumplida;
import co.concesionario.garantias.lectura.LecturaFallida;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Los errores salen como ProblemDetail (RFC 9457), con un "codigo" que el frontend puede leer. */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

	@ExceptionHandler
	ProblemDetail reglaIncumplida(ReglaIncumplida e) {
		HttpStatus estado = switch (e.codigo()) {
			case MOTIVO_REQUERIDO, TIPO_DE_PIEZA_NO_EXISTE -> HttpStatus.BAD_REQUEST;
			case APROBADOR_INCORRECTO -> HttpStatus.FORBIDDEN;
			case SOLICITUD_NO_EXISTE -> HttpStatus.NOT_FOUND;
			case PIEZA_YA_RECLAMADA, SOLICITUD_YA_DECIDIDA -> HttpStatus.CONFLICT;
			case FECHA_FACTURA_FUTURA, GARANTIA_VENCIDA -> HttpStatus.UNPROCESSABLE_CONTENT;
		};
		ProblemDetail problema = problema(estado, e.codigo().name(), e.getMessage());
		e.existente()
			.ifPresent(s -> problema.setProperty("solicitudExistente", Map.of("id", s.id(), "numero", s.numero())));
		return problema;
	}

	@ExceptionHandler
	ProblemDetail lecturaFallida(LecturaFallida e) {
		HttpStatus estado = switch (e.motivo()) {
			case LECTURA_NO_DISPONIBLE -> HttpStatus.SERVICE_UNAVAILABLE;
			case ARCHIVO_NO_ADMITIDO -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
			case FACTURA_ILEGIBLE -> HttpStatus.UNPROCESSABLE_CONTENT;
			case LECTOR_SIN_RESPUESTA -> HttpStatus.BAD_GATEWAY;
		};
		return problema(estado, e.motivo().name(), e.getMessage());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errores = new LinkedHashMap<>();
		e.getBindingResult().getFieldErrors().forEach(c -> errores.putIfAbsent(c.getField(), c.getDefaultMessage()));
		ProblemDetail problema = problema(status, "DATOS_INVALIDOS", "Revise los campos marcados.");
		problema.setProperty("errores", errores);
		return handleExceptionInternal(e, problema, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return handleExceptionInternal(e,
				problema(status, "DATOS_INVALIDOS", "La petición tiene un dato con formato inválido."), headers,
				status, request);
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		return handleExceptionInternal(e,
				problema(status, "DATOS_INVALIDOS", "Un parámetro de la dirección tiene un valor inválido."), headers,
				status, request);
	}

	/** Los errores que arma Spring llegan sin cuerpo y en inglés. Aquí reciben el mismo formato que los demás. */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object cuerpo, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		Object respuesta = cuerpo != null ? cuerpo : switch (status.value()) {
			case 400 -> problema(status, "DATOS_INVALIDOS", "Falta un parámetro o tiene un valor inválido.");
			case 404 -> problema(status, "RUTA_NO_EXISTE", "Esta dirección no existe.");
			case 405 -> problema(status, "METODO_NO_PERMITIDO", "Esta dirección no admite esa operación.");
			case 413 -> problema(status, "ARCHIVO_MUY_GRANDE", "El archivo pesa más de 10 MB.");
			case 406, 415 -> problema(status, "FORMATO_NO_ADMITIDO", "La API no admite este formato.");
			default -> problema(status, "ERROR", "No se pudo procesar la petición.");
		};
		return super.handleExceptionInternal(e, respuesta, headers, status, request);
	}

	private static ProblemDetail problema(HttpStatusCode estado, String codigo, String detalle) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
		problema.setProperty("codigo", codigo);
		return problema;
	}

}
