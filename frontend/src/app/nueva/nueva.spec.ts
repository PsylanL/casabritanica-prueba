import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TipoPieza } from '../solicitudes';
import { Nueva } from './nueva';

const CATALOGO: TipoPieza[] = [
  { codigo: 'BAT_AUTO', sistema: 'Baterías', nombre: 'Batería automotriz', mesesGarantia: 18 },
  { codigo: 'AMO_DEL', sistema: 'Suspensión', nombre: 'Amortiguador delantero', mesesGarantia: 12 },
  { codigo: 'OTRA', sistema: 'Otras', nombre: 'Otra pieza', mesesGarantia: 12 },
];

describe('Nueva solicitud', () => {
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

  function escribir(campo: string, valor: string) {
    const control = pagina.querySelector<HTMLInputElement>(`[formControlName=${campo}]`)!;
    control.value = valor;
    control.dispatchEvent(new Event('input'));
  }

  function elegirTipo(nombre: string) {
    const combobox = pagina.querySelector<HTMLInputElement>('app-selector-pieza input')!;
    combobox.click();
    TestBed.tick();
    const opcion = Array.from(pagina.querySelectorAll<HTMLElement>('[role=option]')).find((o) =>
      o.textContent?.includes(nombre),
    )!;
    opcion.click();
  }

  function llenar() {
    escribir('clienteDocumento', '1020456789');
    escribir('clienteNombre', 'Marta Ríos');
    escribir('facturaNumero', 'FV-1023');
    escribir('facturaFecha', '2026-10-01');
    elegirTipo('Otra pieza');
    escribir('piezaReferencia', 'AMO-4410');
    escribir('valor', '$2.000.001');
    escribir('descripcionFalla', 'Pierde aceite');
  }

  it('no envía nada si faltan datos y enfoca el primer campo inválido', async () => {
    pagina.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    await fixture.whenStable();
    http.expectNone('/api/solicitudes');
    expect(pagina.textContent).toContain('Elija el tipo de pieza.');
    expect(pagina.textContent).toContain('Este dato es obligatorio.');
    expect(document.activeElement).toBe(pagina.querySelector('app-selector-pieza input'));
  });

  it('muestra el aprobador que responde el servidor antes de guardar', async () => {
    llenar();
    TestBed.tick();
    http
      .expectOne((r) => r.url === '/api/cobertura' && r.params.get('valor') === '2000001')
      .flush({ mesesGarantia: 12, vence: '2027-10-01', vigente: true, aprobador: 'GERENCIA' });
    await fixture.whenStable();
    expect(pagina.querySelector('aside')!.textContent).toContain('La debe aprobar gerencia');
  });

  it('llena el formulario con la factura leída y la pieza que se elige', async () => {
    const selector = pagina.querySelector<HTMLInputElement>('input[type=file]')!;
    Object.defineProperty(selector, 'files', {
      value: [new File(['%PDF'], 'factura.pdf', { type: 'application/pdf' })],
    });
    escribir('clienteNombre', 'Escrito a mano');
    selector.dispatchEvent(new Event('change'));
    await new Promise((listo) => setTimeout(listo));
    http
      .expectOne((r) => r.url === '/api/lectura-facturas' && r.method === 'POST')
      .flush({
        clienteDocumento: '71234567',
        clienteNombre: null,
        facturaNumero: 'FV-3310',
        facturaFecha: null,
        piezas: [
          { referencia: 'BAT-12V70', descripcion: 'Batería', valor: 590000, tipo: 'BAT_AUTO' },
          { referencia: 'AMO-5520', descripcion: 'Amortiguador', valor: 640000, tipo: null },
        ],
      });
    await fixture.whenStable();
    const botones = pagina.querySelectorAll<HTMLButtonElement>('app-lector-factura li button');
    botones[0].click();
    await fixture.whenStable();
    const valor = (campo: string) =>
      pagina.querySelector<HTMLInputElement>(`[formControlName=${campo}]`)!.value;
    const combobox = pagina.querySelector<HTMLInputElement>('app-selector-pieza input')!;
    expect(valor('clienteDocumento')).toBe('71234567');
    expect(valor('clienteNombre')).toBe('Escrito a mano');
    expect(valor('facturaNumero')).toBe('FV-3310');
    expect(valor('piezaReferencia')).toBe('BAT-12V70');
    expect(valor('valor')).toBe('590.000');
    expect(combobox.value).toBe('Batería automotriz');

    botones[1].click();
    await fixture.whenStable();
    expect(valor('piezaReferencia')).toBe('AMO-5520');
    expect(combobox.value).toBe('');
  });

  it('enlaza el caso existente cuando la pieza ya se reclamó', async () => {
    llenar();
    pagina.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    TestBed.tick();
    http
      .expectOne((r) => r.url === '/api/cobertura')
      .flush({ mesesGarantia: 12, vence: '2027-10-01', vigente: true, aprobador: 'GERENCIA' });
    const envio = http.expectOne('/api/solicitudes');
    expect(envio.request.body.piezaTipo).toBe('OTRA');
    expect(envio.request.body.valor).toBe(2_000_001);
    envio.flush(
      {
        codigo: 'PIEZA_YA_RECLAMADA',
        detail: 'Esta pieza de esta factura ya se reclamó en el caso GAR-0001.',
        solicitudExistente: { id: 1, numero: 'GAR-0001' },
      },
      { status: 409, statusText: 'Conflict' },
    );
    await fixture.whenStable();
    const enlace = pagina.querySelector<HTMLAnchorElement>('.aviso a')!;
    expect(enlace.getAttribute('href')).toBe('/solicitudes/1');
  });
});
