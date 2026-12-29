import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  imports: [RouterLink, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  template: `
    <header>
      <a routerLink="/solicitudes">Garantías de repuestos</a>
    </header>
    <main>
      <router-outlet />
    </main>
  `,
})
export class App {}
