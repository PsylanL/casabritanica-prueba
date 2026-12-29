import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component, inject } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Campo } from '../campo';
import { TipoPieza } from '../solicitudes';
import { SelectorPieza } from './selector-pieza';

const CATALOGO: TipoPieza[] = [
  { codigo: 'BAT_AUTO', sistema: 'Baterías', nombre: 'Batería automotriz', mesesGarantia: 18 },
  { codigo: 'BAT_MOTO', sistema: 'Baterías', nombre: 'Batería de moto', mesesGarantia: 6 },
  { codigo: 'FRE_PAS', sistema: 'Frenos', nombre: 'Pastillas de freno', mesesGarantia: 12 },
  { codigo: 'MOT_BOM', sistema: 'Motor', nombre: 'Bomba de aceite', mesesGarantia: 24 },
  { codigo: 'OTRA', sistema: 'Otras', nombre: 'Otra pieza', mesesGarantia: 12 },
];

@Component({
  imports: [Campo, ReactiveFormsModule, SelectorPieza],
  template: `
    <form [formGroup]="formulario" (ngSubmit)="envios = envios + 1">
      <app-campo etiqueta="Tipo de pieza">
        <app-selector-pieza formControlName="piezaTipo" />
      </app-campo>
      <button type="submit">Enviar</button>
    </form>
  `,
})
class FormularioPrueba {
  readonly formulario = inject(NonNullableFormBuilder).group({
    piezaTipo: '',
  });
  envios = 0;
}

describe('SelectorPieza', () => {
  let fixture: ComponentFixture<FormularioPrueba>;
  let http: HttpTestingController;
  let pagina: HTMLElement;

  function crear(cargarCatalogo = true) {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(FormularioPrueba);
    http = TestBed.inject(HttpTestingController);
    pagina = fixture.nativeElement;
    TestBed.tick();
    if (cargarCatalogo) {
      http.expectOne('/api/tipos-pieza').flush(CATALOGO);
    }
  }

  function entrada(): HTMLInputElement {
    return pagina.querySelector<HTMLInputElement>('input[role=combobox]')!;
  }

  function escribir(texto: string) {
    const input = entrada();
    input.value = texto;
    input.dispatchEvent(new Event('input'));
  }

  function tecla(key: string) {
    const evento = new KeyboardEvent('keydown', { key, cancelable: true, bubbles: true });
    entrada().dispatchEvent(evento);
    return evento;
  }

  it('agrupa por sistema y muestra los meses de garantía que envía la API', async () => {
    crear();
    await fixture.whenStable();

    entrada().focus();
    entrada().dispatchEvent(new FocusEvent('focus'));
    await fixture.whenStable();

    const lista = pagina.querySelector<HTMLElement>('[role=listbox]')!;
    expect(entrada().getAttribute('aria-expanded')).toBe('true');
    expect(entrada().getAttribute('aria-controls')).toBe(lista.id);

    const grupos = Array.from(pagina.querySelectorAll('[role=group]'));
    expect(grupos).toHaveLength(4);
    expect(grupos[0].textContent).toContain('Baterías');
    expect(grupos[0].textContent).toContain('Batería automotriz');
    expect(grupos[0].textContent).toContain('18 meses');
    expect(grupos[2].textContent).toContain('Motor');
    expect(grupos[2].textContent).toContain('24 meses');
  });

  it('filtra por nombre y sistema sin distinguir tildes ni mayúsculas', async () => {
    crear();
    await fixture.whenStable();

    escribir('bateria');
    await fixture.whenStable();
    let opciones = Array.from(pagina.querySelectorAll('[role=option]'));
    expect(opciones.map((o) => o.querySelector('.nombre')?.textContent)).toEqual([
      'Batería automotriz',
      'Batería de moto',
    ]);

    escribir('FRENO');
    await fixture.whenStable();
    opciones = Array.from(pagina.querySelectorAll('[role=option]'));
    expect(opciones.map((o) => o.querySelector('.nombre')?.textContent)).toEqual([
      'Pastillas de freno',
    ]);

    escribir('motor');
    await fixture.whenStable();
    opciones = Array.from(pagina.querySelectorAll('[role=option]'));
    expect(opciones.map((o) => o.querySelector('.nombre')?.textContent)).toEqual([
      'Bomba de aceite',
    ]);
  });

  it('elige con el teclado sin enviar el formulario y cierra con Escape o Tab', async () => {
    crear();
    await fixture.whenStable();

    escribir('bateria');
    await fixture.whenStable();

    tecla('ArrowDown');
    await fixture.whenStable();
    const opciones = Array.from(pagina.querySelectorAll<HTMLElement>('[role=option]'));
    expect(entrada().getAttribute('aria-activedescendant')).toBe(opciones[0].id);

    tecla('End');
    await fixture.whenStable();
    expect(entrada().getAttribute('aria-activedescendant')).toBe(opciones[1].id);

    tecla('Home');
    await fixture.whenStable();
    expect(entrada().getAttribute('aria-activedescendant')).toBe(opciones[0].id);

    tecla('ArrowDown');
    await fixture.whenStable();
    expect(entrada().getAttribute('aria-activedescendant')).toBe(opciones[1].id);

    tecla('ArrowUp');
    await fixture.whenStable();
    expect(entrada().getAttribute('aria-activedescendant')).toBe(opciones[0].id);

    const enter = tecla('Enter');
    await fixture.whenStable();
    expect(enter.defaultPrevented).toBe(true);
    expect(fixture.componentInstance.formulario.controls.piezaTipo.value).toBe('BAT_AUTO');
    expect(entrada().value).toBe('Batería automotriz');
    expect(entrada().getAttribute('aria-expanded')).toBe('false');
    expect(fixture.componentInstance.envios).toBe(0);

    entrada().click();
    await fixture.whenStable();
    expect(entrada().getAttribute('aria-expanded')).toBe('true');

    tecla('Escape');
    await fixture.whenStable();
    expect(entrada().getAttribute('aria-expanded')).toBe('false');

    entrada().click();
    await fixture.whenStable();
    expect(entrada().getAttribute('aria-expanded')).toBe('true');

    tecla('Tab');
    await fixture.whenStable();
    expect(entrada().getAttribute('aria-expanded')).toBe('false');
  });

  it('al salir sin elegir restaura el nombre elegido o deja el campo vacío', async () => {
    crear();
    await fixture.whenStable();

    escribir('texto suelto');
    await fixture.whenStable();
    entrada().dispatchEvent(new FocusEvent('blur'));
    await fixture.whenStable();
    expect(entrada().value).toBe('');
    expect(fixture.componentInstance.formulario.controls.piezaTipo.value).toBe('');

    entrada().click();
    await fixture.whenStable();
    const freno = Array.from(pagina.querySelectorAll<HTMLElement>('[role=option]')).find((o) =>
      o.textContent?.includes('Pastillas de freno'),
    )!;
    const mousedown = new MouseEvent('mousedown', { cancelable: true, bubbles: true });
    freno.dispatchEvent(mousedown);
    expect(mousedown.defaultPrevented).toBe(true);
    freno.click();
    await fixture.whenStable();
    expect(fixture.componentInstance.formulario.controls.piezaTipo.value).toBe('FRE_PAS');
    expect(entrada().value).toBe('Pastillas de freno');
    expect(entrada().getAttribute('aria-expanded')).toBe('false');

    escribir('otra busqueda');
    await fixture.whenStable();
    entrada().dispatchEvent(new FocusEvent('blur'));
    await fixture.whenStable();
    expect(entrada().value).toBe('Pastillas de freno');
    expect(fixture.componentInstance.formulario.controls.piezaTipo.value).toBe('FRE_PAS');
  });

  it('con texto escrito, Enter elige la primera opción u Otra pieza si ninguna coincide', async () => {
    crear();
    await fixture.whenStable();
    const control = fixture.componentInstance.formulario.controls.piezaTipo;

    escribir('pastillas');
    await fixture.whenStable();
    expect(tecla('Enter').defaultPrevented).toBe(true);
    await fixture.whenStable();
    expect(control.value).toBe('FRE_PAS');
    expect(entrada().value).toBe('Pastillas de freno');

    escribir('carburador');
    await fixture.whenStable();
    expect(pagina.querySelector('.vacio')!.getAttribute('role')).toBe('status');
    expect(tecla('Enter').defaultPrevented).toBe(true);
    await fixture.whenStable();
    expect(control.value).toBe('OTRA');
    expect(entrada().value).toBe('Otra pieza');
    expect(fixture.componentInstance.envios).toBe(0);
  });

  it('ofrece seleccionar Otra pieza cuando ninguna coincide', async () => {
    crear();
    await fixture.whenStable();

    escribir('carburador');
    await fixture.whenStable();
    const vacio = pagina.querySelector('.vacio')!;
    expect(vacio.textContent?.replace(/\s+/g, ' ').trim()).toBe(
      'Ninguna pieza coincide. Use Otra pieza.',
    );

    vacio.querySelector<HTMLButtonElement>('button')!.click();
    await fixture.whenStable();
    expect(fixture.componentInstance.formulario.controls.piezaTipo.value).toBe('OTRA');
    expect(entrada().value).toBe('Otra pieza');
    expect(entrada().getAttribute('aria-expanded')).toBe('false');
  });

  it('permite escribir mientras carga y muestra error con reintento si falla', async () => {
    crear(false);
    TestBed.tick();

    expect(entrada().disabled).toBe(false);
    escribir('bateria');
    TestBed.tick();
    expect(pagina.querySelector('[role=listbox]')?.textContent).toContain('Cargando');

    http
      .expectOne('/api/tipos-pieza')
      .flush(
        { detail: 'No se pudo cargar el catálogo.' },
        { status: 500, statusText: 'Server Error' },
      );
    await fixture.whenStable();

    const alerta = pagina.querySelector('[role=alert]')!;
    expect(alerta.textContent).toContain('No se pudo cargar el catálogo.');

    alerta.querySelector<HTMLButtonElement>('button')!.click();
    TestBed.tick();
    http.expectOne('/api/tipos-pieza').flush(CATALOGO);
    await fixture.whenStable();

    expect(pagina.querySelector('[role=alert]')).toBeNull();
    const opciones = Array.from(pagina.querySelectorAll('[role=option]'));
    expect(opciones).toHaveLength(2);
  });
});
