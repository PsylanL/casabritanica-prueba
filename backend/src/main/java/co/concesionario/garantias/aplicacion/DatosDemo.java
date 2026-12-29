package co.concesionario.garantias.aplicacion;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;

import co.concesionario.garantias.datos.CatalogoPiezas;
import co.concesionario.garantias.datos.RepositorioSolicitudes;
import co.concesionario.garantias.dominio.Aprobador;
import co.concesionario.garantias.dominio.NuevaSolicitud;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Casos de ejemplo para el perfil "demo". Solo se cargan si la tabla está vacía. */
@Component
@Profile("demo")
class DatosDemo implements CommandLineRunner {

	private final RepositorioSolicitudes repositorio;

	private final CatalogoPiezas catalogo;

	private final Clock reloj;

	DatosDemo(RepositorioSolicitudes repositorio, CatalogoPiezas catalogo, Clock reloj) {
		this.repositorio = repositorio;
		this.catalogo = catalogo;
		this.reloj = reloj;
	}

	@Override
	public void run(String... args) {
		if (!repositorio.estaVacio()) {
			return;
		}
		LocalDate hoy = LocalDate.now(reloj);
		long amortiguador = registrar(12, new NuevaSolicitud("1020456789", "Marta Ríos", "FV-1023",
				hoy.minusMonths(3), "AMO-4410", "AMORTIGUADOR", 480_000,
				"El amortiguador delantero derecho pierde aceite."));
		long caja = registrar(9, new NuevaSolicitud("900345678-1", "Transportes El Roble SAS", "FV-0987",
				hoy.minusMonths(8), "CAJ-7702", "CAJA_MECANICA", 6_350_000,
				"La caja no entra en tercera en caliente."));
		registrar(4, new NuevaSolicitud("79812345", "Jorge Peña", "FV-1101", hoy.minusMonths(2), "BAT-12V60",
				"BATERIA", 520_000, "La batería no retiene carga de un día para otro."));
		registrar(2, new NuevaSolicitud("52678901", "Luisa Cárdenas", "FV-1088", hoy.minusMonths(5), "TUR-3301",
				"TURBOCARGADOR", 3_900_000, "El turbo silba y pierde potencia en subida."));
		registrar(0, new NuevaSolicitud("1098765432", "Andrés Gil", "FV-0954", hoy.minusMonths(11), "ALT-2205",
				"ALTERNADOR", 2_000_000, "El alternador deja de cargar por encima de 3.000 rpm."));
		servicioHace(11).aprobar(amortiguador, Aprobador.JEFE_REPUESTOS, "Carlos Mejía");
		servicioHace(7).rechazar(caja, Aprobador.GERENCIA, "Ana Lucía Torres",
				"El peritaje encontró un golpe externo en la carcasa.");
	}

	private long registrar(int dias, NuevaSolicitud nueva) {
		return servicioHace(dias).registrar(nueva).id();
	}

	/** El mismo servicio con el reloj atrasado, para que los casos no parezcan todos de hoy. */
	private ServicioSolicitudes servicioHace(int dias) {
		return new ServicioSolicitudes(repositorio, catalogo, Clock.offset(reloj, Duration.ofDays(-dias)));
	}

}
