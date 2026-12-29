import { CurrencyPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, DestroyRef, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FacturaLeida, PiezaLeida, SolicitudesApi, leerProblema } from '../solicitudes';
import { reducirFoto } from './reducir-foto';

const PESO_MAXIMO = 10 * 1024 * 1024;

/** Propone los datos del formulario a partir de una foto. Si el servidor no tiene clave, no se muestra. */
@Component({
  imports: [CurrencyPipe],
  selector: 'app-lector-factura',
  styleUrl: './lector-factura.css',
  templateUrl: './lector-factura.html',
})
export class LectorFactura {
  private readonly api = inject(SolicitudesApi);
  private readonly destruccion = inject(DestroyRef);

  readonly lecturaIniciada = output<void>();
  readonly facturaLeida = output<FacturaLeida>();
  readonly piezaElegida = output<PiezaLeida>();

  protected readonly lectura = httpResource<{ disponible: boolean }>(() => '/api/lectura-facturas');
  protected readonly leyendo = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly piezas = signal<PiezaLeida[]>([]);
  protected readonly elegida = signal<PiezaLeida | null>(null);
  protected readonly lista = signal(false);

  protected async leer(selector: HTMLInputElement) {
    const archivo = selector.files?.[0];
    // Se limpia para poder elegir otra vez el mismo archivo.
    selector.value = '';
    if (!archivo || this.leyendo()) {
      return;
    }
    this.leyendo.set(true);
    this.lista.set(false);
    this.error.set(null);
    this.piezas.set([]);
    this.elegida.set(null);
    const foto = await reducirFoto(archivo);
    if (this.destruccion.destroyed) {
      return;
    }
    // nginx rechaza lo que pase de ahí con una página que no trae mensaje.
    if (foto.size > PESO_MAXIMO) {
      this.leyendo.set(false);
      this.error.set('El archivo pesa más de 10 MB.');
      return;
    }
    this.lecturaIniciada.emit();
    this.api
      .leerFactura(foto)
      .pipe(takeUntilDestroyed(this.destruccion))
      .subscribe({
        next: (factura) => {
          this.leyendo.set(false);
          this.lista.set(true);
          this.piezas.set(factura.piezas);
          this.facturaLeida.emit(factura);
          if (factura.piezas.length === 1) {
            this.elegir(factura.piezas[0]);
          }
        },
        error: (error) => {
          this.leyendo.set(false);
          this.error.set(leerProblema(error).detail);
        },
      });
  }

  protected elegir(pieza: PiezaLeida) {
    this.elegida.set(pieza);
    this.piezaElegida.emit(pieza);
  }
}
