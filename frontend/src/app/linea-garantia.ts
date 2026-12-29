import { DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { diasEntre } from './fechas';

/** Barra de tiempo: de la factura al vencimiento, con una marca en el día en que se evalúa. */
@Component({
  imports: [DatePipe],
  selector: 'app-linea-garantia',
  template: `
    <div class="marca" aria-hidden="true">
      <span [style.left.%]="posicion()" [style.transform]="'translateX(-' + posicion() + '%)'">{{
        etiqueta()
      }}</span>
    </div>
    <div class="barra" [class.vencida]="vencida()" aria-hidden="true">
      <div class="cubierto" [style.width.%]="cubierto()"></div>
      <div class="punto" [style.left.%]="posicion()"></div>
    </div>
    <dl>
      <div>
        <dt>Factura</dt>
        <dd>{{ desde() | date: 'dd/MM/yyyy' }}</dd>
      </div>
      <div
        class="fin"
        [style.left.%]="etiquetaFin()"
        [style.transform]="'translateX(-' + etiquetaFin() + '%)'"
      >
        <dt>{{ vencida() ? 'Venció' : 'Vence' }}</dt>
        <dd>{{ hasta() | date: 'dd/MM/yyyy' }}</dd>
      </div>
    </dl>
  `,
  styles: `
    :host {
      display: block;
    }
    .marca {
      position: relative;
      height: 26px;
      font-weight: 600;
    }
    .marca span {
      position: absolute;
      white-space: nowrap;
      transition:
        left 300ms ease-out,
        transform 300ms ease-out;
    }
    .barra {
      position: relative;
      height: 12px;
      border-radius: 2px;
      background: var(--rojo-claro);
    }
    .cubierto {
      height: 100%;
      border-radius: 2px;
      background: #9cc3b3;
      transition:
        width 300ms ease-out,
        background-color 150ms;
    }
    .vencida .cubierto {
      background: #c5ccc9;
    }
    .punto {
      position: absolute;
      top: -4px;
      width: 4px;
      height: 20px;
      margin-left: -2px;
      background: var(--tinta);
      transition:
        left 300ms ease-out,
        background-color 150ms;
    }
    .vencida .punto {
      background: var(--rojo);
    }
    dl {
      position: relative;
      margin-top: 8px;
    }
    .fin {
      position: absolute;
      top: 0;
      text-align: right;
      transition:
        left 300ms ease-out,
        transform 300ms ease-out;
    }
    dt {
      color: var(--tinta-suave);
    }
    dd {
      font-weight: 600;
      font-variant-numeric: tabular-nums;
    }
  `,
})
export class LineaGarantia {
  readonly desde = input.required<string>();
  readonly hasta = input.required<string>();
  readonly evaluada = input.required<string>();
  readonly etiqueta = input.required<string>();

  protected readonly vencida = computed(() => this.evaluada() > this.hasta());

  private readonly total = computed(() =>
    diasEntre(this.desde(), this.vencida() ? this.evaluada() : this.hasta()),
  );
  protected readonly cubierto = computed(
    () => (100 * diasEntre(this.desde(), this.hasta())) / this.total(),
  );
  /** La fecha va bajo el fin de la garantía, sin llegar a pisar la de la factura. */
  protected readonly etiquetaFin = computed(() => Math.max(this.cubierto(), 50));
  protected readonly posicion = computed(
    () => (100 * diasEntre(this.desde(), this.evaluada())) / this.total(),
  );
}
