import { Component, input } from '@angular/core';

@Component({
  selector: 'app-campo',
  template: `
    <label>
      <span class="etiqueta">{{ etiqueta() }}</span>
      <ng-content />
      @if (error()) {
        <span class="error">{{ error() }}</span>
      }
    </label>
  `,
  styles: `
    :host {
      display: block;
    }
    .etiqueta {
      display: block;
      margin-bottom: 0.25rem;
      font-weight: 600;
    }
    .error {
      display: block;
      margin-top: 0.25rem;
      color: var(--rojo);
      font-size: 0.95rem;
    }
  `,
})
export class Campo {
  readonly etiqueta = input.required<string>();
  readonly error = input<string | null>(null);
}
