import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export type Estado = 'PENDIENTE' | 'APROBADA' | 'RECHAZADA';
export type Aprobador = 'JEFE_REPUESTOS' | 'GERENCIA';

export interface TipoPieza {
  codigo: string;
  sistema: string;
  nombre: string;
  mesesGarantia: number;
}

export interface NuevaSolicitud {
  clienteDocumento: string;
  clienteNombre: string;
  facturaNumero: string;
  facturaFecha: string;
  piezaReferencia: string;
  piezaTipo: string;
  valor: number;
  descripcionFalla: string;
}

export interface Solicitud extends NuevaSolicitud {
  id: number;
  numero: string;
  piezaTipoNombre: string;
  mesesGarantia: number;
  garantiaVence: string;
  aprobador: Aprobador;
  estado: Estado;
  decididoPor: string | null;
  decididoEn: string | null;
  motivoRechazo: string | null;
  creadoEn: string;
}

export interface Cobertura {
  mesesGarantia: number;
  vence: string;
  vigente: boolean;
  aprobador: Aprobador | null;
}

export interface Decision {
  accion: 'APROBAR' | 'RECHAZAR';
  rol: Aprobador;
  nombre: string;
  motivo: string | null;
}

/** Lo que se alcanzó a leer de una factura. Lo que no se leyó llega en null. */
export interface FacturaLeida {
  clienteDocumento: string | null;
  clienteNombre: string | null;
  facturaNumero: string | null;
  facturaFecha: string | null;
  piezas: PiezaLeida[];
}

export interface PiezaLeida {
  referencia: string | null;
  descripcion: string | null;
  valor: number | null;
  tipo: string | null;
}

/** Error de la API: ProblemDetail con los campos propios de este backend. */
export interface Problema {
  codigo?: string;
  detail: string;
  errores?: Record<string, string>;
  solicitudExistente?: { id: number; numero: string };
}

export const NOMBRE_ESTADO: Record<Estado, string> = {
  PENDIENTE: 'Pendiente',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
};

export const NOMBRE_APROBADOR: Record<Aprobador, string> = {
  JEFE_REPUESTOS: 'Jefe de repuestos',
  GERENCIA: 'Gerencia',
};

/** Para usar dentro de una frase: "la debe aprobar el jefe de repuestos". */
export const APROBADOR_EN_FRASE: Record<Aprobador, string> = {
  JEFE_REPUESTOS: 'el jefe de repuestos',
  GERENCIA: 'gerencia',
};

export function leerProblema(error: unknown): Problema {
  if (error instanceof HttpErrorResponse && typeof error.error?.detail === 'string') {
    return error.error;
  }
  return { detail: 'No se pudo conectar con el servidor. Intente de nuevo.' };
}

@Injectable({ providedIn: 'root' })
export class SolicitudesApi {
  private readonly http = inject(HttpClient);

  registrar(nueva: NuevaSolicitud) {
    return this.http.post<Solicitud>('/api/solicitudes', nueva);
  }

  leerFactura(archivo: Blob) {
    const cuerpo = new FormData();
    cuerpo.append('archivo', archivo, 'factura');
    return this.http.post<FacturaLeida>('/api/lectura-facturas', cuerpo);
  }

  decidir(id: number, decision: Decision) {
    return this.http.post<Solicitud>(`/api/solicitudes/${id}/decision`, decision);
  }
}
