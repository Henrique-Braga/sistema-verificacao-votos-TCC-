import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ToastComponent } from './shared/toast/toast.component';

/**
 * Shell do aplicativo: topbar + sidebar de navegação + área principal
 * com o router-outlet das 3 telas. Réplica da estrutura `.app` do mockup
 * aprovado, trocando a navegação por clique em JS puro por `routerLink`.
 */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet, ToastComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css',
})
export class AppComponent {}
