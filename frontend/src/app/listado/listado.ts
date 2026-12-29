import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpParams, httpResource } from '@angular/common/http';
import { Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Estado, NOMBRE_APROBADOR, NOMBRE_ESTADO, Solicitud, leerProblema } from '../solicitudes';

@Component({
  imports: [CurrencyPipe, DatePipe, RouterLink],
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
  protected readonly hayFiltros = computed(() => this.parametros().keys().length > 0);
  protected readonly enlaceCsv = computed(() => {
    const consulta = this.parametros().toString();
    return '/api/solicitudes/exportar' + (consulta ? '?' + consulta : '');
  });
  protected readonly error = computed(() => {
    const error = this.solicitudes.error();
    return error ? leerProblema(error).detail : null;
  });

  protected buscar(texto: string) {
    clearTimeout(this.esperaBusqueda);
    this.esperaBusqueda = setTimeout(() => this.filtrar({ texto: texto.trim() || null }), 300);
  }

  protected filtrar(cambio: { aprobador?: string | null; texto?: string | null }) {
    this.router.navigate(['/solicitudes'], {
      queryParams: cambio,
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }
}
