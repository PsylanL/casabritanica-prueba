import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { FacturaLeida, TipoPieza } from '../solicitudes';
import { Nueva } from '../nueva/nueva';

const CATALOGO: TipoPieza[] = [
  { codigo: 'BATERIA', sistema: 'Baterías', nombre: 'Batería de arranque', mesesGarantia: 6 },
  { codigo: 'OTRA', sistema: 'Otras', nombre: 'Otra pieza', mesesGarantia: 12 },
];

const PRIMERA: FacturaLeida = {
  clienteDocumento: '71234567',
  clienteNombre: 'Julián Restrepo',
  facturaNumero: 'FV-3310',
  facturaFecha: null,
  piezas: [{ referencia: 'BAT-12V70', descripcion: 'Batería', valor: 590000, tipo: 'BATERIA' }],
};

/** Se prueba dentro del formulario, que es donde quedan los datos leídos. */
describe('Lector de facturas', () => {
  let fixture: ComponentFixture<Nueva>;
  let http: HttpTestingController;
  let pagina: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    fixture = TestBed.createComponent(Nueva);
    http = TestBed.inject(HttpTestingController);
    pagina = fixture.nativeElement;
    TestBed.tick();
    http.expectOne('/api/lectura-facturas').flush({ disponible: true });
    http.expectOne('/api/tipos-pieza').flush(CATALOGO);
    await fixture.whenStable();
  });

  function selector() {
    return pagina.querySelector<HTMLInputElement>('input[type=file]')!;
  }

  async function subir(peso = 4) {
    const archivo = new File(['%PDF'], 'factura.pdf', { type: 'application/pdf' });
    Object.defineProperty(archivo, 'size', { value: peso });
    Object.defineProperty(selector(), 'files', { value: [archivo], configurable: true });
    selector().dispatchEvent(new Event('change'));
    await new Promise((listo) => setTimeout(listo));
  }

  function lectura() {
    return http.expectOne((r) => r.url === '/api/lectura-facturas' && r.method === 'POST');
  }

  async function leer(factura: FacturaLeida) {
    await subir();
    lectura().flush(factura);
    await fixture.whenStable();
  }

  function campo(nombre: string) {
    return pagina.querySelector<HTMLInputElement>(`[formControlName=${nombre}]`)!;
  }

  function escribir(nombre: string, valor: string) {
    campo(nombre).value = valor;
    campo(nombre).dispatchEvent(new Event('input'));
  }

  function tipo() {
    return pagina.querySelector<HTMLInputElement>('app-selector-pieza input')!.value;
  }

  it('muestra el mensaje del servidor si la lectura falla', async () => {
    await subir();
    lectura().flush(
      { codigo: 'FACTURA_ILEGIBLE', detail: 'No se pudieron leer los datos.' },
      { status: 422, statusText: 'Unprocessable Content' },
    );
    await fixture.whenStable();
    const aviso = pagina.querySelector('app-lector-factura [role=alert]')!;
    expect(aviso.textContent).toContain('No se pudieron leer los datos.');
    expect(selector().disabled).toBe(false);
  });

  it('mientras lee no admite otro archivo', async () => {
    await subir();
    await fixture.whenStable();
    expect(selector().disabled).toBe(true);
    expect(pagina.querySelector('app-lector-factura [role=status]')!.textContent).toContain(
      'Leyendo la factura',
    );
    await subir();
    lectura().flush(PRIMERA);
    await fixture.whenStable();
    expect(selector().disabled).toBe(false);
    expect(campo('facturaNumero').value).toBe('FV-3310');
  });

  it('una segunda factura no conserva los datos que dejó la primera', async () => {
    await leer(PRIMERA);
    expect(campo('clienteNombre').value).toBe('Julián Restrepo');
    expect(campo('piezaReferencia').value).toBe('BAT-12V70');
    expect(tipo()).toBe('Batería de arranque');

    await leer({
      clienteDocumento: '900345678',
      clienteNombre: null,
      facturaNumero: 'FV-4000',
      facturaFecha: null,
      piezas: [
        { referencia: 'AMO-1', descripcion: 'Amortiguador', valor: 640000, tipo: null },
        { referencia: 'FIL-2', descripcion: 'Filtro', valor: 45000, tipo: null },
      ],
    });
    expect(campo('clienteDocumento').value).toBe('900345678');
    expect(campo('clienteNombre').value).toBe('');
    expect(campo('facturaNumero').value).toBe('FV-4000');
    expect(campo('piezaReferencia').value).toBe('');
    expect(campo('valor').value).toBe('');
    expect(tipo()).toBe('');
  });

  it('lo escrito a mano sobrevive a otra lectura', async () => {
    escribir('descripcionFalla', 'No retiene carga');
    await leer(PRIMERA);
    escribir('clienteNombre', 'Julián Restrepo Gómez');

    await subir();
    await fixture.whenStable();
    expect(campo('clienteNombre').value).toBe('Julián Restrepo Gómez');
    expect(campo('descripcionFalla').value).toBe('No retiene carga');
    expect(campo('clienteDocumento').value).toBe('');

    lectura().flush({ ...PRIMERA, clienteNombre: null, piezas: [] });
    await fixture.whenStable();
    expect(campo('clienteNombre').value).toBe('Julián Restrepo Gómez');
    expect(campo('descripcionFalla').value).toBe('No retiene carga');
  });

  it('no envía un archivo de más de 10 MB', async () => {
    await subir(10 * 1024 * 1024 + 1);
    await fixture.whenStable();
    http.expectNone((r) => r.method === 'POST');
    expect(pagina.querySelector('app-lector-factura [role=alert]')!.textContent).toContain(
      'El archivo pesa más de 10 MB.',
    );
    expect(selector().disabled).toBe(false);
  });
});
