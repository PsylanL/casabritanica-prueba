import { HttpResourceRef } from '@angular/common/http';
import { linkedSignal } from '@angular/core';

/** Conserva los datos anteriores mientras llegan los nuevos, para que la pantalla no parpadee. */
export function ultimoValor<T>(recurso: HttpResourceRef<T | undefined>) {
  return linkedSignal<T | undefined, T | undefined>({
    source: () => (recurso.hasValue() ? recurso.value() : undefined),
    computation: (nuevo, previo) =>
      nuevo ?? (recurso.status() === 'loading' ? previo?.value : undefined),
  }).asReadonly();
}
