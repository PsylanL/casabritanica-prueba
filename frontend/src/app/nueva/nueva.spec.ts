import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Nueva } from './nueva';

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
    await fixture.whenStable();
  });

  function escribir(campo: string, valor: string) {
    const control = pagina.querySelector<HTMLInputElement>(`[formControlName=${campo}]`)!;
    control.value = valor;
    control.dispatchEvent(new Event('input'));
  }

  function llenar() {
    escribir('clienteDocumento', '1020456789');
    escribir('clienteNombre', 'Marta Ríos');
    escribir('facturaNumero', 'FV-1023');
    escribir('facturaFecha', '2026-10-01');
    pagina.querySelector<HTMLInputElement>('input[value=OTRA]')!.click();
    escribir('piezaReferencia', 'AMO-4410');
    escribir('valor', '$2.000.001');
    escribir('descripcionFalla', 'Pierde aceite');
  }

  it('no envía nada si faltan datos', async () => {
    pagina.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    await fixture.whenStable();
    http.expectNone('/api/solicitudes');
    expect(pagina.textContent).toContain('Este dato es obligatorio.');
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

  it('enlaza el caso existente cuando la pieza ya se reclamó', async () => {
    llenar();
    pagina.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    TestBed.tick();
    http
      .expectOne((r) => r.url === '/api/cobertura')
      .flush({ mesesGarantia: 12, vence: '2027-10-01', vigente: true, aprobador: 'GERENCIA' });
    const envio = http.expectOne('/api/solicitudes');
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
