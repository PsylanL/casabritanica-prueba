import { fechaEnColombia, haceCuanto } from './fechas';

describe('fechas en Colombia', () => {
  it('a las 10:30 p. m. en Bogotá todavía es el mismo día', () => {
    expect(fechaEnColombia(new Date('2026-12-29T03:30:00Z'))).toBe('2026-12-28');
  });

  it.each([
    ['2026-12-28T14:00:00Z', 'hoy'],
    ['2026-12-28T03:00:00Z', 'ayer'],
    ['2026-12-24T14:00:00Z', 'hace 4 días'],
  ])('desde %s: %s', (instante, esperado) => {
    expect(haceCuanto(instante, new Date('2026-12-29T03:30:00Z'))).toBe(esperado);
  });
});
