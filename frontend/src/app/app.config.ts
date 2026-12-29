import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import es from '@angular/common/locales/es-CO';
import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding, withViewTransitions } from '@angular/router';
import { routes } from './app.routes';

registerLocaleData(es);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideHttpClient(),
    provideRouter(
      routes,
      withComponentInputBinding(),
      withViewTransitions({
        skipInitialTransition: true,
        // Filtrar no cambia de pantalla, así que no lleva transición.
        onViewTransitionCreated: ({ transition, from, to }) => {
          if (from.firstChild?.routeConfig === to.firstChild?.routeConfig) {
            transition.skipTransition();
          }
        },
      }),
    ),
    { provide: LOCALE_ID, useValue: 'es-CO' },
  ],
};
