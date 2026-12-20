import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { DecimalPipe } from '@angular/common';
import { CreditApi } from '../services/credit-api';
import { CreditRequest } from '../model/credit.model';

/** Depot d'une demande depuis Angular : saisie -> confirmation -> reference. */
@Component({
  selector: 'app-credit-new',
  imports: [FormsModule, RouterLink, DecimalPipe],
  template: `
    <div class="container py-4" style="max-width: 640px">
      <h3>Nouvelle demande de crédit</h3>

      @if (created(); as c) {
        <div class="alert alert-success mt-3">
          <h5 class="alert-heading">Demande enregistrée</h5>
          <p class="mb-1">Votre référence : <strong class="fs-5">{{ c.reference }}</strong></p>
          <p class="mb-0">Statut : <span class="badge text-bg-warning">En attente</span></p>
        </div>
        <a class="btn btn-primary" routerLink="/credits/mine">Voir mes demandes</a>
      } @else if (confirming()) {
        <div class="card mt-3">
          <div class="card-body">
            <h5 class="card-title">Récapitulatif</h5>
            <p class="mb-1">Montant : <strong>{{ amount() | number: '1.0-2' }} MAD</strong></p>
            <p>Durée : <strong>{{ durationMonths() }} mois</strong></p>
            <button class="btn btn-success me-2" (click)="submit()" [disabled]="sending()">
              Confirmer le dépôt
            </button>
            <button class="btn btn-outline-secondary" (click)="confirming.set(false)" [disabled]="sending()">
              Modifier
            </button>
          </div>
        </div>
      } @else {
        <form class="mt-3" (ngSubmit)="review()">
          <div class="mb-3">
            <label class="form-label" for="amount">Montant (MAD)</label>
            <input id="amount" name="amount" type="number" class="form-control" [(ngModel)]="amount" min="1000" max="1000000" required />
            <div class="form-text">Entre 1 000 et 1 000 000.</div>
          </div>
          <div class="mb-3">
            <label class="form-label" for="months">Durée (mois)</label>
            <input id="months" name="months" type="number" class="form-control" [(ngModel)]="durationMonths" min="6" max="360" required />
            <div class="form-text">Entre 6 et 360 mois.</div>
          </div>
          <button class="btn btn-primary" type="submit">Continuer</button>
        </form>
      }

      @if (error()) {
        <div class="alert alert-danger mt-3">{{ error() }}</div>
      }
    </div>
  `,
})
export class CreditNew {
  private readonly api = inject(CreditApi);

  amount = signal<number | null>(null);
  durationMonths = signal<number | null>(null);
  confirming = signal(false);
  sending = signal(false);
  created = signal<CreditRequest | null>(null);
  error = signal('');

  review(): void {
    const amount = this.amount();
    const months = this.durationMonths();
    if (!amount || amount < 1000 || amount > 1_000_000 || !months || months < 6 || months > 360) {
      this.error.set('Veuillez saisir un montant (1 000 à 1 000 000) et une durée (6 à 360 mois) valides.');
      return;
    }
    this.error.set('');
    this.confirming.set(true);
  }

  submit(): void {
    this.sending.set(true);
    this.api.create(this.amount()!, this.durationMonths()!).subscribe({
      next: (request) => {
        this.created.set(request);
        this.sending.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.error.set(e.error?.detail ?? 'Le dépôt a échoué, veuillez réessayer.');
        this.sending.set(false);
        this.confirming.set(false);
      },
    });
  }
}
