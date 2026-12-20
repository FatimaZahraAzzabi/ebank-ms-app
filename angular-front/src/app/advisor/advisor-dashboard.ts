import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CreditApi } from '../services/credit-api';
import { CreditStats } from '../model/credit.model';

/** Tableau de bord conseiller : les deux canaux alimentent les memes indicateurs. */
@Component({
  selector: 'app-advisor-dashboard',
  imports: [FormsModule],
  template: `
    <div class="container py-4">
      <h3>Tableau de bord</h3>

      <div class="row g-2 align-items-end my-3">
        <div class="col-auto">
          <label class="form-label mb-0" for="from">Période de dépôt : du</label>
          <input id="from" type="date" class="form-control" [ngModel]="from()" (ngModelChange)="from.set($event); load()" />
        </div>
        <div class="col-auto">
          <label class="form-label mb-0" for="to">au</label>
          <input id="to" type="date" class="form-control" [ngModel]="to()" (ngModelChange)="to.set($event); load()" />
        </div>
        <div class="col-auto">
          <button class="btn btn-outline-secondary" (click)="reset()">Toute la période</button>
          <button class="btn btn-outline-primary ms-2" (click)="load()">Actualiser</button>
        </div>
      </div>

      @if (error()) {
        <div class="alert alert-danger">{{ error() }}</div>
      }
      @if (stats(); as s) {
        <div class="row g-3">
          <div class="col-md-3"><div class="card text-bg-warning"><div class="card-body">
            <div class="fs-1 fw-bold">{{ s.pending }}</div>En attente</div></div></div>
          <div class="col-md-3"><div class="card text-bg-success"><div class="card-body">
            <div class="fs-1 fw-bold">{{ s.accepted }}</div>Acceptées</div></div></div>
          <div class="col-md-3"><div class="card text-bg-danger"><div class="card-body">
            <div class="fs-1 fw-bold">{{ s.refused }}</div>Refusées</div></div></div>
          <div class="col-md-3"><div class="card text-bg-light border"><div class="card-body">
            <div class="fs-3 fw-bold">{{ delay(s.averageDecisionSeconds) }}</div>Délai moyen de décision</div></div></div>
        </div>
        <p class="text-muted mt-3">{{ s.total }} demande(s) déposée(s) sur la période (Angular + Telegram).</p>
      }
    </div>
  `,
})
export class AdvisorDashboard {
  private readonly api = inject(CreditApi);

  stats = signal<CreditStats | null>(null);
  from = signal('');
  to = signal('');
  error = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.api.stats(this.from(), this.to()).subscribe({
      next: (s) => {
        this.stats.set(s);
        this.error.set('');
      },
      error: () => this.error.set('Impossible de charger les indicateurs.'),
    });
  }

  reset(): void {
    this.from.set('');
    this.to.set('');
    this.load();
  }

  /** Delai moyen depot -> decision, en format lisible. */
  delay(seconds: number | null): string {
    if (seconds === null || seconds === undefined) {
      return '—';
    }
    const s = Math.round(seconds);
    if (s < 60) return `${s} s`;
    if (s < 3600) return `${Math.floor(s / 60)} min ${s % 60} s`;
    return `${Math.floor(s / 3600)} h ${Math.floor((s % 3600) / 60)} min`;
  }
}
