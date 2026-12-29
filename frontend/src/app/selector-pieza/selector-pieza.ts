import { httpResource } from '@angular/common/http';
import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  effect,
  forwardRef,
  inject,
  linkedSignal,
  signal,
  untracked,
} from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { TipoPieza, leerProblema } from '../solicitudes';

interface GrupoPiezas {
  sistema: string;
  idEtiqueta: string;
  piezas: TipoPieza[];
}

let siguienteId = 0;

function normalizar(texto: string): string {
  return texto
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .trim();
}

@Component({
  selector: 'app-selector-pieza',
  styleUrl: './selector-pieza.css',
  templateUrl: './selector-pieza.html',
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => SelectorPieza),
      multi: true,
    },
  ],
})
export class SelectorPieza implements ControlValueAccessor {
  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly inyector = inject(Injector);
  private readonly idBase = `selector-pieza-${++siguienteId}`;

  protected readonly idLista = `${this.idBase}-lista`;

  private alCambiar: (valor: string) => void = () => {};
  private alTocar: () => void = () => {};

  protected readonly recurso = httpResource<TipoPieza[]>(() => '/api/tipos-pieza');
  protected readonly catalogo = computed(() =>
    this.recurso.hasValue() ? this.recurso.value() : [],
  );
  protected readonly cargando = computed(() => this.recurso.isLoading());
  protected readonly errorCarga = computed(() => {
    const error = this.recurso.error();
    return error ? leerProblema(error).detail : null;
  });

  protected readonly codigoSeleccionado = signal('');
  protected readonly texto = signal('');
  protected readonly filtrando = signal(false);
  protected readonly abierto = signal(false);
  protected readonly deshabilitado = signal(false);

  protected readonly piezaSeleccionada = computed(
    () => this.catalogo().find((p) => p.codigo === this.codigoSeleccionado()) ?? null,
  );

  protected readonly filtradas = computed(() => {
    const lista = this.catalogo();
    const consulta = this.filtrando() ? normalizar(this.texto()) : '';
    if (!consulta) {
      return lista;
    }
    return lista.filter(
      (pieza) =>
        normalizar(pieza.nombre).includes(consulta) || normalizar(pieza.sistema).includes(consulta),
    );
  });

  protected readonly grupos = computed<GrupoPiezas[]>(() => {
    const mapa = new Map<string, TipoPieza[]>();
    for (const pieza of this.filtradas()) {
      const lista = mapa.get(pieza.sistema);
      if (lista) {
        lista.push(pieza);
      } else {
        mapa.set(pieza.sistema, [pieza]);
      }
    }
    return Array.from(mapa.entries(), ([sistema, piezas], indice) => ({
      sistema,
      idEtiqueta: `${this.idBase}-grupo-${indice}`,
      piezas,
    }));
  });

  protected readonly opcionesVisibles = computed(() =>
    this.grupos().flatMap((grupo) => grupo.piezas),
  );

  protected readonly indiceActivo = linkedSignal<TipoPieza[], number>({
    source: () => this.opcionesVisibles(),
    computation: () => -1,
  });

  protected readonly listaAbierta = computed(() => this.abierto() && !this.errorCarga());

  protected readonly activa = computed(() => {
    const indice = this.indiceActivo();
    const opciones = this.opcionesVisibles();
    return indice >= 0 && indice < opciones.length ? opciones[indice] : null;
  });

  protected readonly idActiva = computed(() => {
    const opcion = this.activa();
    return this.listaAbierta() && opcion ? this.idOpcion(opcion.codigo) : null;
  });

  constructor() {
    // Si el valor llega antes de que cargue el catálogo, muestra el nombre apenas esté listo.
    effect(() => {
      const pieza = this.piezaSeleccionada();
      if (pieza && !untracked(() => this.filtrando())) {
        this.texto.set(pieza.nombre);
      }
    });
  }

  writeValue(valor: string | null): void {
    const codigo = valor ?? '';
    this.codigoSeleccionado.set(codigo);
    this.filtrando.set(false);
    this.cerrar();
    const pieza = this.catalogo().find((p) => p.codigo === codigo);
    this.texto.set(pieza?.nombre ?? '');
  }

  registerOnChange(fn: (valor: string) => void): void {
    this.alCambiar = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.alTocar = fn;
  }

  setDisabledState(deshabilitado: boolean): void {
    this.deshabilitado.set(deshabilitado);
    if (deshabilitado) {
      this.cerrar();
    }
  }

  protected idOpcion(codigo: string): string {
    return `${this.idBase}-op-${codigo}`;
  }

  protected abrir() {
    if (this.deshabilitado()) {
      return;
    }
    this.abierto.set(true);
  }

  protected alEscribir(evento: Event) {
    const entrada = evento.target as HTMLInputElement;
    this.texto.set(entrada.value);
    this.filtrando.set(true);
    this.abierto.set(true);
  }

  protected alSalir(evento: FocusEvent) {
    if (
      this.abierto() &&
      evento.relatedTarget instanceof Node &&
      this.elemento.nativeElement.contains(evento.relatedTarget)
    ) {
      return;
    }
    this.cerrar();
    this.filtrando.set(false);
    this.texto.set(this.piezaSeleccionada()?.nombre ?? '');
    this.alTocar();
  }

  protected alTecla(evento: KeyboardEvent) {
    const opciones = this.opcionesVisibles();
    switch (evento.key) {
      case 'ArrowDown':
        evento.preventDefault();
        if (!this.abierto()) {
          this.abrir();
          if (opciones.length > 0) {
            this.moverActiva(0);
          }
          return;
        }
        if (opciones.length > 0) {
          const siguiente = (this.indiceActivo() + 1) % opciones.length;
          this.moverActiva(siguiente);
        }
        return;

      case 'ArrowUp':
        evento.preventDefault();
        if (!this.abierto()) {
          this.abrir();
          if (opciones.length > 0) {
            this.moverActiva(opciones.length - 1);
          }
          return;
        }
        if (opciones.length > 0) {
          const actual = this.indiceActivo();
          const anterior = actual <= 0 ? opciones.length - 1 : actual - 1;
          this.moverActiva(anterior);
        }
        return;

      case 'Home':
        if (this.listaAbierta() && opciones.length > 0) {
          evento.preventDefault();
          this.moverActiva(0);
        }
        return;

      case 'End':
        if (this.listaAbierta() && opciones.length > 0) {
          evento.preventDefault();
          this.moverActiva(opciones.length - 1);
        }
        return;

      case 'Enter':
        if (this.listaAbierta()) {
          evento.preventDefault();
          // Con texto escrito y sin opción marcada, Enter elige la primera, u "Otra pieza" si no hay ninguna.
          const escrito = this.filtrando() && this.texto().trim() !== '';
          const opcion = this.activa() ?? (escrito ? opciones[0] : null);
          if (opcion) {
            this.seleccionar(opcion.codigo, opcion.nombre);
          } else if (escrito && this.recurso.hasValue()) {
            this.seleccionarOtra();
          }
        }
        return;

      case 'Escape':
        if (this.abierto()) {
          evento.preventDefault();
          evento.stopPropagation();
          this.cerrar();
        }
        return;

      case 'Tab':
        if (this.abierto()) {
          this.cerrar();
        }
        return;
    }
  }

  protected marcarActivaPorCodigo(codigo: string) {
    const indice = this.opcionesVisibles().findIndex((p) => p.codigo === codigo);
    if (indice >= 0) {
      this.indiceActivo.set(indice);
    }
  }

  protected elegir(pieza: TipoPieza, evento: Event) {
    evento.preventDefault();
    evento.stopPropagation();
    this.seleccionar(pieza.codigo, pieza.nombre);
  }

  protected elegirOtra(evento: Event) {
    evento.preventDefault();
    evento.stopPropagation();
    this.seleccionarOtra();
  }

  protected reintentar(evento: Event) {
    evento.preventDefault();
    evento.stopPropagation();
    this.recurso.reload();
    // El botón desaparece al recargar: sin esto el foco se pierde y la lista queda abierta sin poder cerrarse.
    this.elemento.nativeElement.querySelector('input')?.focus();
  }

  private seleccionarOtra() {
    const otra = this.catalogo().find((p) => p.codigo === 'OTRA');
    this.seleccionar(otra?.codigo ?? 'OTRA', otra?.nombre ?? 'Otra pieza');
  }

  private seleccionar(codigo: string, nombre: string) {
    this.codigoSeleccionado.set(codigo);
    this.texto.set(nombre);
    this.filtrando.set(false);
    this.cerrar();
    this.alCambiar(codigo);
    this.alTocar();
  }

  private cerrar() {
    this.abierto.set(false);
    this.indiceActivo.set(-1);
  }

  private moverActiva(indice: number) {
    this.indiceActivo.set(indice);
    afterNextRender(
      () => {
        const id = this.idActiva();
        if (id) {
          document.getElementById(id)?.scrollIntoView?.({ block: 'nearest' });
        }
      },
      { injector: this.inyector },
    );
  }
}
