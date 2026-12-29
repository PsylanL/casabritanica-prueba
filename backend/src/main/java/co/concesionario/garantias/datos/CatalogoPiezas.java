package co.concesionario.garantias.datos;

import java.util.List;
import java.util.Optional;

import co.concesionario.garantias.dominio.TipoPieza;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogoPiezas {

	private final JdbcClient jdbc;

	CatalogoPiezas(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/** "Otra pieza" va al final, para que se elija solo si ninguna otra sirve. */
	public List<TipoPieza> listar() {
		return jdbc.sql("""
				SELECT codigo, sistema, nombre, meses_garantia FROM tipo_pieza
				ORDER BY codigo = 'OTRA', sistema COLLATE "es-x-icu", nombre COLLATE "es-x-icu"
				""").query(TipoPieza.class).list();
	}

	public Optional<TipoPieza> buscar(String codigo) {
		return jdbc.sql("SELECT codigo, sistema, nombre, meses_garantia FROM tipo_pieza WHERE codigo = :codigo")
			.param("codigo", codigo)
			.query(TipoPieza.class)
			.optional();
	}

}
