import { Routes } from '@angular/router';
import { Detalle } from './detalle/detalle';
import { Listado } from './listado/listado';
import { Nueva } from './nueva/nueva';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'solicitudes' },
  { path: 'solicitudes', component: Listado, title: 'Solicitudes de garantía' },
  { path: 'solicitudes/nueva', component: Nueva, title: 'Nueva solicitud' },
  { path: 'solicitudes/:id', component: Detalle, title: 'Detalle de la solicitud' },
  { path: '**', redirectTo: 'solicitudes' },
];
