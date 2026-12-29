import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export type Estado = 'PENDIENTE' | 'APROBADA' | 'RECHAZADA';
export type Aprobador = 'JEFE_REPUESTOS' | 'GERENCIA';
export type TipoPieza = 'BATERIA' | 'OTRA';

export interface NuevaSolicitud {
  clienteDocumento: string;
  clienteNombre: string;
  facturaNumero: string;
  facturaFecha: string;
  piezaReferencia: string;
  piezaTipo: TipoPieza;
  valor: number;
  descripcionFalla: string;
}

export interface Solicitud extends NuevaSolicitud {
  id: number;
  numero: string;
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

export const NOMBRE_TIPO: Record<TipoPieza, string> = {
  BATERIA: 'Batería',
  OTRA: 'Otra pieza',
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

  decidir(id: number, decision: Decision) {
    return this.http.post<Solicitud>(`/api/solicitudes/${id}/decision`, decision);
  }
}
