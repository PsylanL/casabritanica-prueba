import { CurrencyPipe, DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, computed, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Campo } from '../campo';
import { fechaEnColombia } from '../fechas';
import { LineaGarantia } from '../linea-garantia';
import {
  APROBADOR_EN_FRASE,
  Aprobador,
  Decision,
  NOMBRE_APROBADOR,
  NOMBRE_ESTADO,
  NOMBRE_TIPO,
  Solicitud,
  SolicitudesApi,
  leerProblema,
} from '../solicitudes';

@Component({
  imports: [Campo, CurrencyPipe, DatePipe, LineaGarantia, ReactiveFormsModule, RouterLink],
  selector: 'app-detalle',
  styleUrl: './detalle.css',
  templateUrl: './detalle.html',
})
export class Detalle {
  private readonly api = inject(SolicitudesApi);

  readonly id = input.required<string>();

  protected readonly nombreAprobador = NOMBRE_APROBADOR;
  protected readonly aprobadorEnFrase = APROBADOR_EN_FRASE;
  protected readonly nombreEstado = NOMBRE_ESTADO;
  protected readonly nombreTipo = NOMBRE_TIPO;
  protected readonly horaColombia = '-0500';

  protected readonly solicitud = httpResource<Solicitud>(
    () => `/api/solicitudes/${encodeURIComponent(this.id())}`,
  );
  protected readonly errorCarga = computed(() => {
    const error = this.solicitud.error();
    return error ? leerProblema(error).detail : null;
  });
  protected readonly registrada = computed(() =>
    this.solicitud.hasValue() ? fechaEnColombia(new Date(this.solicitud.value().creadoEn)) : '',
  );

  protected readonly formulario = inject(NonNullableFormBuilder).group({
    rol: '' as Aprobador | '',
    nombre: '',
    motivo: '',
  });
  protected readonly accion = signal<Decision['accion'] | null>(null);
  protected readonly enviando = signal(false);
  protected readonly errores = signal<Record<string, string>>({});
  protected readonly aviso = signal<string | null>(null);

  protected elegir(accion: Decision['accion']) {
    this.accion.set(accion);
    this.errores.set({});
    this.aviso.set(null);
  }

  protected decidir(solicitud: Solicitud) {
    const accion = this.accion();
    const { rol, nombre, motivo } = this.formulario.getRawValue();
    const errores: Record<string, string> = {};
    if (!rol) {
      errores['rol'] = 'Elija su cargo.';
    }
    if (!nombre.trim()) {
      errores['nombre'] = 'Escriba su nombre.';
    }
    if (accion === 'RECHAZAR' && !motivo.trim()) {
      errores['motivo'] = 'Escriba el motivo del rechazo.';
    }
    this.errores.set(errores);
    this.aviso.set(null);
    if (!accion || !rol || Object.keys(errores).length > 0 || this.enviando()) {
      return;
    }

    this.enviando.set(true);
    const decision = { accion, rol, nombre, motivo: accion === 'RECHAZAR' ? motivo : null };
    this.api.decidir(solicitud.id, decision).subscribe({
      next: (decidida) => {
        this.solicitud.set(decidida);
        this.enviando.set(false);
      },
      error: (error) => {
        const problema = leerProblema(error);
        this.errores.set(problema.errores ?? {});
        this.aviso.set(problema.detail);
        this.enviando.set(false);
        if (problema.codigo === 'SOLICITUD_YA_DECIDIDA') {
          this.aviso.set('Otra persona ya decidió esta solicitud. Este es el resultado.');
          this.solicitud.reload();
        }
      },
    });
  }
}
