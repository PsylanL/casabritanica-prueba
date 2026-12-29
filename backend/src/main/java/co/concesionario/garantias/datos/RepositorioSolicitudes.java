package co.concesionario.garantias.datos;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.Clave;
import co.concesionario.garantias.dominio.Cobertura;
import co.concesionario.garantias.dominio.EstadoSolicitud;
import co.concesionario.garantias.dominio.NuevaSolicitud;
import co.concesionario.garantias.dominio.Solicitud;
import co.concesionario.garantias.dominio.Texto;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RepositorioSolicitudes {

	private static final Pattern NUMERO_DE_CASO = Pattern.compile("GAR0*(\\d{1,18})");

	private static final String CON_TIPO = "SELECT s.*, t.nombre AS pieza_tipo_nombre FROM solicitud s"
			+ " JOIN tipo_pieza t ON t.codigo = s.pieza_tipo ";

	/** Para RETURNING, que no admite JOIN. */
	private static final String NOMBRE_DEL_TIPO = "(SELECT nombre FROM tipo_pieza WHERE codigo = pieza_tipo)"
			+ " AS pieza_tipo_nombre";

	private final JdbcClient jdbc;

	RepositorioSolicitudes(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/** Devuelve vacío si la pieza de esa factura ya fue reclamada. Lo decide la restricción única de la tabla. */
	public Optional<Solicitud> insertar(NuevaSolicitud nueva, Cobertura cobertura, Aprobador aprobador,
			Instant ahora) {
		return jdbc.sql("""
				INSERT INTO solicitud (cliente_documento, cliente_nombre, factura_numero, factura_clave, factura_fecha,
				    pieza_referencia, pieza_clave, pieza_tipo, valor, descripcion_falla, meses_garantia,
				    garantia_vence, aprobador, creado_en)
				VALUES (:documento, :nombre, :factura, :facturaClave, :fecha, :referencia, :piezaClave, :tipo, :valor,
				    :falla, :meses, :vence, :aprobador, :ahora)
				ON CONFLICT (factura_clave, pieza_clave) DO NOTHING
				RETURNING *, %s
				""".formatted(NOMBRE_DEL_TIPO))
			.param("documento", nueva.clienteDocumento())
			.param("nombre", nueva.clienteNombre())
			.param("factura", nueva.facturaNumero())
			.param("facturaClave", Clave.de(nueva.facturaNumero()))
			.param("fecha", nueva.facturaFecha())
			.param("referencia", nueva.piezaReferencia())
			.param("piezaClave", Clave.de(nueva.piezaReferencia()))
			.param("tipo", nueva.piezaTipo())
			.param("valor", nueva.valor())
			.param("falla", nueva.descripcionFalla())
			.param("meses", cobertura.mesesGarantia())
			.param("vence", cobertura.vence())
			.param("aprobador", aprobador.name())
			.param("ahora", ahora.atOffset(ZoneOffset.UTC))
			.query(RepositorioSolicitudes::leer)
			.optional();
	}

	/** Devuelve vacío si la solicitud ya no estaba pendiente, así dos decisiones a la vez no se pisan. */
	public Optional<Solicitud> decidir(long id, EstadoSolicitud estado, String decididoPor, String motivoRechazo,
			Instant ahora) {
		return jdbc.sql("""
				UPDATE solicitud
				SET estado = :estado, decidido_por = :decididoPor, decidido_en = :ahora,
				    motivo_rechazo = cast(:motivo AS text)
				WHERE id = :id AND estado = 'PENDIENTE'
				RETURNING *, %s
				""".formatted(NOMBRE_DEL_TIPO))
			.param("id", id)
			.param("estado", estado.name())
			.param("decididoPor", decididoPor)
			.param("motivo", motivoRechazo)
			.param("ahora", ahora.atOffset(ZoneOffset.UTC))
			.query(RepositorioSolicitudes::leer)
			.optional();
	}

	public Optional<Solicitud> buscarPorId(long id) {
		return jdbc.sql(CON_TIPO + "WHERE s.id = :id")
			.param("id", id)
			.query(RepositorioSolicitudes::leer)
			.optional();
	}

	public Optional<Solicitud> buscarPorPieza(String facturaNumero, String piezaReferencia) {
		return jdbc.sql(CON_TIPO + "WHERE factura_clave = :factura AND pieza_clave = :pieza")
			.param("factura", Clave.de(facturaNumero))
			.param("pieza", Clave.de(piezaReferencia))
			.query(RepositorioSolicitudes::leer)
			.optional();
	}

	public List<Solicitud> listar(Filtro filtro) {
		String texto = filtro.texto() == null ? "" : Texto.limpiar(filtro.texto());
		String clave = Clave.de(texto);
		Matcher numero = NUMERO_DE_CASO.matcher(clave);
		Long id = numero.matches() ? Long.valueOf(numero.group(1)) : null;
		return jdbc.sql(CON_TIPO + """
				WHERE (cast(:estado AS text) IS NULL OR estado = :estado)
				  AND (cast(:aprobador AS text) IS NULL OR aprobador = :aprobador)
				  AND (:texto = ''
				    OR s.id = cast(:id AS bigint)
				    OR strpos(%1$s, %3$s) > 0
				    OR strpos(%2$s, %3$s) > 0
				    OR (:clave <> '' AND (strpos(factura_clave, :clave) > 0 OR strpos(pieza_clave, :clave) > 0))
				    OR (:documento <> '' AND strpos(cliente_documento, :documento) > 0))
				ORDER BY s.id DESC
				""".formatted(sinTildes("cliente_nombre"), sinTildes("t.nombre"), sinTildes(":texto")))
			.param("estado", filtro.estado() == null ? null : filtro.estado().name())
			.param("aprobador", filtro.aprobador() == null ? null : filtro.aprobador().name())
			.param("texto", texto)
			.param("id", id)
			.param("clave", clave)
			.param("documento", texto.replaceAll("[.\\s]", ""))
			.query(RepositorioSolicitudes::leer)
			.list();
	}

	public boolean estaVacio() {
		return jdbc.sql("SELECT NOT EXISTS (SELECT 1 FROM solicitud)").query(Boolean.class).single();
	}

	/** En minúsculas y sin tildes, para que "rios" encuentre "Ríos". */
	private static String sinTildes(String expresion) {
		return "translate(lower(" + expresion + "), 'áéíóúüñÁÉÍÓÚÜÑ', 'aeiouunaeiouun')";
	}

	private static Solicitud leer(ResultSet fila, int numeroDeFila) throws SQLException {
		OffsetDateTime decididoEn = fila.getObject("decidido_en", OffsetDateTime.class);
		return new Solicitud(fila.getLong("id"), fila.getString("cliente_documento"),
				fila.getString("cliente_nombre"), fila.getString("factura_numero"),
				fila.getObject("factura_fecha", LocalDate.class), fila.getString("pieza_referencia"),
				fila.getString("pieza_tipo"), fila.getString("pieza_tipo_nombre"), fila.getLong("valor"),
				fila.getString("descripcion_falla"), fila.getInt("meses_garantia"),
				fila.getObject("garantia_vence", LocalDate.class), Aprobador.valueOf(fila.getString("aprobador")),
				EstadoSolicitud.valueOf(fila.getString("estado")), fila.getString("decidido_por"),
				decididoEn == null ? null : decididoEn.toInstant(), fila.getString("motivo_rechazo"),
				fila.getObject("creado_en", OffsetDateTime.class).toInstant());
	}

}
