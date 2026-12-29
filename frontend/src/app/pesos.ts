/** Lee un valor como lo escribe la gente: "$2.000.000", "2,000,000" o "2000000". Null si no es claro. */
export function leerPesos(texto: string): number | null {
  const limpio = texto.replace(/[$\s]/g, '');
  if (!/^(\d+|\d{1,3}(\.\d{3})+|\d{1,3}(,\d{3})+)$/.test(limpio)) {
    return null;
  }
  return Number(limpio.replace(/[.,]/g, ''));
}

export function escribirPesos(valor: number): string {
  return valor.toString().replace(/\B(?=(\d{3})+$)/g, '.');
}
