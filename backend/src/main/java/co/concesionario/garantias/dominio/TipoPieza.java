package co.concesionario.garantias.dominio;

public enum TipoPieza {

	BATERIA(6), OTRA(12);

	private final int mesesGarantia;

	TipoPieza(int mesesGarantia) {
		this.mesesGarantia = mesesGarantia;
	}

	public int mesesGarantia() {
		return mesesGarantia;
	}

}
