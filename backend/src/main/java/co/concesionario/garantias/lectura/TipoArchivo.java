package co.concesionario.garantias.lectura;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Se reconoce por los primeros bytes. El nombre y el tipo que declara el navegador se pueden falsear. */
enum TipoArchivo {

	JPEG("image", "image/jpeg"), PNG("image", "image/png"), WEBP("image", "image/webp"),
	PDF("document", "application/pdf");

	/** Nombre que usa la API de Gemini para esta clase de contenido. */
	final String contenido;

	final String mime;

	TipoArchivo(String contenido, String mime) {
		this.contenido = contenido;
		this.mime = mime;
	}

	static Optional<TipoArchivo> reconocer(byte[] archivo) {
		String inicio = new String(archivo, 0, Math.min(archivo.length, 12), StandardCharsets.ISO_8859_1);
		if (inicio.startsWith("ÿØÿ")) {
			return Optional.of(JPEG);
		}
		if (inicio.startsWith("PNG", 1)) {
			return Optional.of(PNG);
		}
		if (inicio.startsWith("RIFF") && inicio.endsWith("WEBP")) {
			return Optional.of(WEBP);
		}
		return inicio.startsWith("%PDF") ? Optional.of(PDF) : Optional.empty();
	}

}
