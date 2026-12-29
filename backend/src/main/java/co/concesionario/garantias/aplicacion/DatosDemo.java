package co.concesionario.garantias.aplicacion;

import java.time.Clock;
import java.time.LocalDate;

import co.concesionario.garantias.datos.RepositorioSolicitudes;
import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.NuevaSolicitud;
import co.concesionario.garantias.dominio.TipoPieza;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Casos de ejemplo para el perfil "demo". Solo se cargan si la tabla está vacía. */
@Component
@Profile("demo")
class DatosDemo implements CommandLineRunner {

	private final ServicioSolicitudes servicio;

	private final RepositorioSolicitudes repositorio;

	private final Clock reloj;

	DatosDemo(ServicioSolicitudes servicio, RepositorioSolicitudes repositorio, Clock reloj) {
		this.servicio = servicio;
		this.repositorio = repositorio;
		this.reloj = reloj;
	}

	@Override
	public void run(String... args) {
		if (!repositorio.estaVacio()) {
			return;
		}
		LocalDate hoy = LocalDate.now(reloj);
		long amortiguador = registrar("1020456789", "Marta Ríos", "FV-1023", hoy.minusMonths(3), "AMO-4410",
				TipoPieza.OTRA, 480_000, "El amortiguador delantero derecho pierde aceite.");
		long caja = registrar("900345678-1", "Transportes El Roble SAS", "FV-0987", hoy.minusMonths(8), "CAJ-7702",
				TipoPieza.OTRA, 6_350_000, "La caja no entra en tercera en caliente.");
		registrar("79812345", "Jorge Peña", "FV-1101", hoy.minusMonths(2), "BAT-12V60", TipoPieza.BATERIA, 520_000,
				"La batería no retiene carga de un día para otro.");
		registrar("52678901", "Luisa Cárdenas", "FV-1088", hoy.minusMonths(5), "TUR-3301", TipoPieza.OTRA, 3_900_000,
				"El turbo silba y pierde potencia en subida.");
		registrar("1098765432", "Andrés Gil", "FV-0954", hoy.minusMonths(11), "ALT-2205", TipoPieza.OTRA, 2_000_000,
				"El alternador deja de cargar por encima de 3.000 rpm.");
		servicio.aprobar(amortiguador, Aprobador.JEFE_REPUESTOS, "Carlos Mejía");
		servicio.rechazar(caja, Aprobador.GERENCIA, "Ana Lucía Torres",
				"El peritaje encontró un golpe externo en la carcasa.");
	}

	private long registrar(String documento, String nombre, String factura, LocalDate fecha, String referencia,
			TipoPieza tipo, long valor, String falla) {
		return servicio
			.registrar(new NuevaSolicitud(documento, nombre, factura, fecha, referencia, tipo, valor, falla))
			.id();
	}

}
