import { httpResource } from '@angular/common/http';
import { Component, ElementRef, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Campo } from '../campo';
import { fechaEnColombia } from '../fechas';
import { LineaGarantia } from '../linea-garantia';
import { escribirPesos, leerPesos } from '../pesos';
import {
  APROBADOR_EN_FRASE,
  Cobertura,
  Problema,
  SolicitudesApi,
  TipoPieza,
  leerProblema,
} from '../solicitudes';
import { ultimoValor } from '../ultimo-valor';

function conTexto(control: AbstractControl<string>) {
  return control.value.trim() ? null : { mensaje: 'Este dato es obligatorio.' };
}

function valorEnPesos(control: AbstractControl<string>) {
  const valor = leerPesos(control.value);
  return valor !== null && valor > 0
    ? null
    : { mensaje: 'Escriba el valor en pesos, sin centavos. Por ejemplo: 850.000.' };
}

@Component({
  imports: [Campo, LineaGarantia, ReactiveFormsModule, RouterLink],
  selector: 'app-nueva',
  styleUrl: './nueva.css',
  templateUrl: './nueva.html',
})
export class Nueva {
  private readonly api = inject(SolicitudesApi);
  private readonly router = inject(Router);
  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef);

  protected readonly aprobadorEnFrase = APROBADOR_EN_FRASE;
  protected readonly hoy = fechaEnColombia(new Date());
  protected readonly guardando = signal(false);
  protected readonly problema = signal<Problema | null>(null);

  protected readonly formulario = inject(NonNullableFormBuilder).group({
    clienteDocumento: ['', conTexto],
    clienteNombre: ['', conTexto],
    facturaNumero: ['', conTexto],
    facturaFecha: ['', conTexto],
    piezaReferencia: ['', conTexto],
    piezaTipo: ['' as TipoPieza | '', Validators.required],
    valor: ['', valorEnPesos],
    descripcionFalla: ['', conTexto],
  });

  private readonly valores = toSignal(this.formulario.valueChanges, {
    initialValue: this.formulario.value,
  });

  /** La regla vive en el servidor. Aquí solo se pregunta el resultado mientras se llena el formulario. */
  private readonly consulta = computed(
    () => {
      const { facturaFecha, piezaTipo, valor } = this.valores();
      if (!facturaFecha || !piezaTipo) {
        return undefined;
      }
      const pesos = leerPesos(valor ?? '');
      return { facturaFecha, piezaTipo, ...(pesos ? { valor: pesos } : {}) };
    },
    { equal: (a, b) => JSON.stringify(a) === JSON.stringify(b) },
  );
  protected readonly cobertura = httpResource<Cobertura>(() => {
    const params = this.consulta();
    return params && { url: '/api/cobertura', params };
  });
  protected readonly garantia = ultimoValor(this.cobertura);
  protected readonly errorCobertura = computed(() => {
    const error = this.cobertura.error();
    return error ? leerProblema(error).detail : null;
  });

  protected error(campo: keyof typeof this.formulario.controls): string | null {
    const control = this.formulario.controls[campo];
    if (!control.touched || !control.errors) {
      return null;
    }
    return control.errors['mensaje'] ?? 'Este dato es obligatorio.';
  }

  protected ordenarValor() {
    const control = this.formulario.controls.valor;
    const pesos = leerPesos(control.value);
    if (pesos !== null) {
      control.setValue(escribirPesos(pesos));
    }
  }

  protected guardar() {
    if (this.guardando()) {
      return;
    }
    this.problema.set(null);
    this.formulario.markAllAsTouched();
    const { piezaTipo, valor, ...datos } = this.formulario.getRawValue();
    const pesos = leerPesos(valor);
    if (this.formulario.invalid || !piezaTipo || pesos === null) {
      this.enfocarPrimerError();
      return;
    }
    this.guardando.set(true);
    this.api.registrar({ ...datos, piezaTipo, valor: pesos }).subscribe({
      // replaceUrl evita que el botón Atrás vuelva a un formulario ya enviado.
      next: (solicitud) =>
        this.router.navigate(['/solicitudes', solicitud.id], { replaceUrl: true }),
      error: (error) => {
        const problema = leerProblema(error);
        for (const [campo, mensaje] of Object.entries(problema.errores ?? {})) {
          this.formulario.get(campo)?.setErrors({ mensaje });
        }
        this.problema.set(problema);
        this.guardando.set(false);
      },
    });
  }

  private enfocarPrimerError() {
    this.elemento.nativeElement
      .querySelector<HTMLElement>('form input.ng-invalid, form textarea.ng-invalid')
      ?.focus();
  }
}
