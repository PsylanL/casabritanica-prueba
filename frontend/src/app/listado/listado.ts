import { CurrencyPipe } from '@angular/common';
import { HttpParams, httpResource } from '@angular/common/http';
import { Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { haceCuanto } from '../fechas';
import {
  APROBADOR_EN_FRASE,
  Aprobador,
  Estado,
  NOMBRE_APROBADOR,
  NOMBRE_ESTADO,
  Solicitud,
  leerProblema,
} from '../solicitudes';
import { ultimoValor } from '../ultimo-valor';

@Component({
  imports: [CurrencyPipe, RouterLink],
  selector: 'app-listado',
  styleUrl: './listado.css',
  templateUrl: './listado.html',
})
export class Listado {
  private readonly router = inject(Router);
  private esperaBusqueda?: ReturnType<typeof setTimeout>;

  // Los filtros viven en la dirección: se pueden compartir y el botón Atrás los recupera.
  readonly estado = input<string>();
  readonly aprobador = input<string>();
  readonly texto = input<string>();

  protected readonly nombreEstado = NOMBRE_ESTADO;
  protected readonly nombreAprobador = NOMBRE_APROBADOR;
  protected readonly aprobadorEnFrase = APROBADOR_EN_FRASE;
  protected readonly haceCuanto = haceCuanto;
  protected readonly pestanas: { estado: Estado | null; nombre: string }[] = [
    { estado: null, nombre: 'Todas' },
    { estado: 'PENDIENTE', nombre: 'Pendientes' },
    { estado: 'APROBADA', nombre: 'Aprobadas' },
    { estado: 'RECHAZADA', nombre: 'Rechazadas' },
  ];

  private readonly parametros = computed(() => {
    let parametros = new HttpParams();
    for (const [nombre, valor] of Object.entries({
      estado: this.estado(),
      aprobador: this.aprobador(),
      texto: this.texto(),
    })) {
      if (valor) {
        parametros = parametros.set(nombre, valor);
      }
    }
    return parametros;
  });

  protected readonly solicitudes = httpResource<Solicitud[]>(() => ({
    url: '/api/solicitudes',
    params: this.parametros(),
  }));
  protected readonly filas = ultimoValor(this.solicitudes);
  protected readonly hayFiltros = computed(() => this.parametros().keys().length > 0);
  protected readonly enlaceCsv = computed(() => {
    const consulta = this.parametros().toString();
    return '/api/solicitudes/exportar' + (consulta ? '?' + consulta : '');
  });
  protected readonly error = computed(() => {
    const error = this.solicitudes.error();
    return error ? leerProblema(error).detail : null;
  });

  private readonly pendientes = httpResource<Solicitud[]>(
    () => '/api/solicitudes?estado=PENDIENTE',
  );

  /** Lo que tiene por decidir cada aprobador, sin importar los filtros del listado. */
  protected readonly colas = computed(() => {
    const pendientes = this.pendientes.hasValue() ? this.pendientes.value() : null;
    return (['JEFE_REPUESTOS', 'GERENCIA'] satisfies Aprobador[]).map((aprobador) => {
      const suyas = pendientes?.filter((s) => s.aprobador === aprobador);
      return {
        aprobador,
        cantidad: suyas?.length,
        valor: suyas?.reduce((suma, s) => suma + s.valor, 0),
      };
    });
  });

  protected buscar(texto: string) {
    clearTimeout(this.esperaBusqueda);
    this.esperaBusqueda = setTimeout(
      () =>
        this.router.navigate(['/solicitudes'], {
          queryParams: { texto: texto.trim() ? texto : null },
          queryParamsHandling: 'merge',
          replaceUrl: true,
        }),
      300,
    );
  }
}
