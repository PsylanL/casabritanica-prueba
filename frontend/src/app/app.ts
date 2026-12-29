import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  template: `
    <header>
      <div class="barra">
        <a class="nombre" routerLink="/solicitudes">Garantías de repuestos</a>
        <a class="nueva" routerLink="/solicitudes/nueva" routerLinkActive="activa"
          >Nueva solicitud</a
        >
      </div>
    </header>
    <main>
      <router-outlet />
    </main>
  `,
})
export class App {}
