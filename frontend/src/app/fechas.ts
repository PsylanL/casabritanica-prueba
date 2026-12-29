const DIA = 24 * 60 * 60 * 1000;
// Colombia no tiene horario de verano, así que la diferencia con UTC es fija.
const BOGOTA = -5 * 60 * 60 * 1000;

const relativo = new Intl.RelativeTimeFormat('es', { numeric: 'auto' });

/** Fecha en Colombia de un instante, como "2026-12-28". */
export function fechaEnColombia(instante: Date): string {
  return new Date(instante.getTime() + BOGOTA).toISOString().slice(0, 10);
}

export function diasEntre(desde: string, hasta: string): number {
  return Math.round((Date.parse(hasta) - Date.parse(desde)) / DIA);
}

/** "hoy", "ayer" o "hace 4 días", contando días de calendario en Colombia. */
export function haceCuanto(instante: string, ahora = new Date()): string {
  const dias = diasEntre(fechaEnColombia(new Date(instante)), fechaEnColombia(ahora));
  return relativo.format(-dias, 'day');
}
