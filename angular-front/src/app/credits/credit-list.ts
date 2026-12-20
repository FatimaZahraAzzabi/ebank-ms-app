import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { CreditApi } from '../services/credit-api';
import { CreditRequest, STATUS_LABELS } from '../model/credit.model';

/** Espace client : toutes ses demandes, qu'elles viennent d'Angular ou de Telegram. */
@Component({
  selector: 'app-credit-list',
  imports: [DatePipe, DecimalPipe],
  template: `
    <div class="container py-4">
      <div class="d-flex justify-content-between align-items-center">
        <h3>Mes demandes de crédit</h3>
        <button class="btn btn-outline-primary btn-sm" (click)="load()">Actualiser</button>
      </div>
      @if (error()) {
        <div class="alert alert-danger mt-3">{{ error() }}</div>
      }
      <table class="table mt-3 align-middle">
        <thead>
          <tr>
            <th>Référence</th><th>Montant</th><th>Durée</th><th>Canal</th><th>Déposée le</th><th>Statut</th><th>Décision</th>
          </tr>
        </thead>
        <tbody>
          @for (r of requests(); track r.reference) {
            <tr>
              <td><code>{{ r.reference }}</code></td>
              <td>{{ r.amount | number: '1.0-2' }} MAD</td>
              <td>{{ r.durationMonths }} mois</td>
              <td>
                <span class="badge text-bg-light"><i class="bi" [class.bi-telegram]="r.channel === 'TELEGRAM'" [class.bi-laptop]="r.channel === 'ANGULAR'"></i> {{ r.channel }}</span>
              </td>
              <td>{{ r.createdAt | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>
                <span class="badge" [class.text-bg-warning]="r.status === 'PENDING'" [class.text-bg-success]="r.status === 'ACCEPTED'" [class.text-bg-danger]="r.status === 'REFUSED'">{{ label(r) }}</span>
              </td>
              <td>{{ r.decisionReason }}</td>
            </tr>
          } @empty {
            <tr><td colspan="7" class="text-muted">Aucune demande pour le moment.</td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
})
export class CreditList {
  private readonly api = inject(CreditApi);
  requests = signal<CreditRequest[]>([]);
  error = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.api.myRequests().subscribe({
      next: (list) => {
        this.requests.set(list);
        this.error.set('');
      },
      error: () => this.error.set('Impossible de charger vos demandes.'),
    });
  }

  label(r: CreditRequest): string {
    return STATUS_LABELS[r.status];
  }
}
