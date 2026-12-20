import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../auth/auth.service';

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    <div class="container py-4">
      <h2>Bienvenue sur E-Bank, {{ auth.username() }}</h2>
      @if (auth.hasRole('CLIENT')) {
        <p class="text-muted">Espace client : déposez et suivez vos demandes de crédit.</p>
        <a class="btn btn-primary me-2" routerLink="/credits/new">Nouvelle demande de crédit</a>
        <a class="btn btn-outline-primary me-2" routerLink="/credits/mine">Mes demandes</a>
        <a class="btn btn-outline-secondary" routerLink="/telegram">Associer Telegram</a>
      }
      @if (auth.hasRole('ADVISOR')) {
        <p class="text-muted">Espace conseiller : traitez les demandes et suivez les indicateurs.</p>
        <a class="btn btn-primary me-2" routerLink="/advisor/requests">Demandes à traiter</a>
        <a class="btn btn-outline-primary" routerLink="/advisor/dashboard">Tableau de bord</a>
      }
    </div>
  `,
})
export class Home {
  protected readonly auth = inject(AuthService);
}
