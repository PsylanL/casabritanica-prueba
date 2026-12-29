import { escribirPesos, leerPesos } from './pesos';

describe('leerPesos', () => {
  it.each([
    ['2000000', 2_000_000],
    ['2.000.000', 2_000_000],
    ['$ 2.000.000', 2_000_000],
    ['2,000,000', 2_000_000],
    ['950', 950],
  ])('lee "%s"', (texto, valor) => {
    expect(leerPesos(texto)).toBe(valor);
  });

  it.each(['', 'abc', '-500', '2.5', '2.000.00', '2.000,50', '1.000,000'])(
    'no adivina "%s"',
    (texto) => {
      expect(leerPesos(texto)).toBeNull();
    },
  );
});

describe('escribirPesos', () => {
  it('separa los miles con punto', () => {
    expect(escribirPesos(2_000_000)).toBe('2.000.000');
    expect(escribirPesos(950)).toBe('950');
  });
});
