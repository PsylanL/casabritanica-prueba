package co.concesionario.garantias.aplicacion;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import co.concesionario.garantias.datos.CatalogoPiezas;
import co.concesionario.garantias.datos.Filtro;
import co.concesionario.garantias.datos.RepositorioSolicitudes;
import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.Cobertura;
import co.concesionario.garantias.dominio.EstadoSolicitud;
import co.concesionario.garantias.dominio.NuevaSolicitud;
import co.concesionario.garantias.dominio.ReglaIncumplida;
import co.concesionario.garantias.dominio.ReglaIncumplida.Codigo;
import co.concesionario.garantias.dominio.Solicitud;
import co.concesionario.garantias.dominio.TipoPieza;
import org.springframework.stereotype.Service;

@Service
public class ServicioSolicitudes {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final RepositorioSolicitudes repositorio;

	private final CatalogoPiezas catalogo;

	private final Clock reloj;

	ServicioSolicitudes(RepositorioSolicitudes repositorio, CatalogoPiezas catalogo, Clock reloj) {
		this.repositorio = repositorio;
		this.catalogo = catalogo;
		this.reloj = reloj;
	}

	public List<TipoPieza> tiposDePieza() {
		return catalogo.listar();
	}

	public Cobertura consultarCobertura(LocalDate fechaFactura, String codigoTipo) {
		TipoPieza tipo = catalogo.buscar(codigoTipo)
			.orElseThrow(() -> new ReglaIncumplida(Codigo.TIPO_DE_PIEZA_NO_EXISTE,
					"Elija un tipo de pieza de la lista."));
		LocalDate hoy = LocalDate.now(reloj);
		if (fechaFactura.isAfter(hoy)) {
			throw new ReglaIncumplida(Codigo.FECHA_FACTURA_FUTURA, "La fecha de la factura no puede ser futura.");
		}
		return Cobertura.calcular(fechaFactura, tipo.mesesGarantia(), hoy);
	}

	public Solicitud registrar(NuevaSolicitud nueva) {
		Cobertura cobertura = consultarCobertura(nueva.facturaFecha(), nueva.piezaTipo());
		if (!cobertura.vigente()) {
			throw new ReglaIncumplida(Codigo.GARANTIA_VENCIDA, "La garantía de %d meses venció el %s."
				.formatted(cobertura.mesesGarantia(), FECHA.format(cobertura.vence())));
		}
		// Esta consulta evita gastar un número de caso en cada duplicado. Quien impide el duplicado es insertar().
		repositorio.buscarPorPieza(nueva.facturaNumero(), nueva.piezaReferencia()).ifPresent(existente -> {
			throw piezaYaReclamada(existente);
		});
		return repositorio.insertar(nueva, cobertura, Aprobador.paraValor(nueva.valor()), reloj.instant())
			.orElseThrow(() -> piezaYaReclamada(
					repositorio.buscarPorPieza(nueva.facturaNumero(), nueva.piezaReferencia()).orElseThrow()));
	}

	public Solicitud aprobar(long id, Aprobador rol, String nombre) {
		return decidir(id, rol, EstadoSolicitud.APROBADA, nombre, null);
	}

	public Solicitud rechazar(long id, Aprobador rol, String nombre, String motivo) {
		if (motivo == null || motivo.isBlank()) {
			throw new ReglaIncumplida(Codigo.MOTIVO_REQUERIDO, "Escriba el motivo del rechazo.");
		}
		return decidir(id, rol, EstadoSolicitud.RECHAZADA, nombre, motivo);
	}

	public Solicitud consultar(long id) {
		return repositorio.buscarPorId(id)
			.orElseThrow(() -> new ReglaIncumplida(Codigo.SOLICITUD_NO_EXISTE, "La solicitud no existe."));
	}

	public List<Solicitud> listar(Filtro filtro) {
		return repositorio.listar(filtro);
	}

	private Solicitud decidir(long id, Aprobador rol, EstadoSolicitud estado, String nombre, String motivo) {
		Solicitud solicitud = consultar(id);
		if (solicitud.aprobador() != rol) {
			throw new ReglaIncumplida(Codigo.APROBADOR_INCORRECTO,
					"Esta solicitud la debe decidir: %s.".formatted(solicitud.aprobador().nombre()));
		}
		return repositorio.decidir(id, estado, nombre, motivo, reloj.instant())
			.orElseThrow(() -> new ReglaIncumplida(Codigo.SOLICITUD_YA_DECIDIDA,
					"Esta solicitud ya fue decidida. Actualice la página para ver el resultado."));
	}

	private static ReglaIncumplida piezaYaReclamada(Solicitud existente) {
		return new ReglaIncumplida(Codigo.PIEZA_YA_RECLAMADA,
				"Esta pieza de esta factura ya se reclamó en el caso %s.".formatted(existente.numero()), existente);
	}

}
