import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { CreditApi } from '../services/credit-api';
import { CreditRequest, CreditStatus, STATUS_LABELS } from '../model/credit.model';

/** Espace conseiller : liste des demandes (Angular + Telegram) et decision motivee. */
@Component({
  selector: 'app-advisor-requests',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <div class="container py-4">
      <h3>Demandes de crédit</h3>

      <div class="row g-2 align-items-end my-3">
        <div class="col-auto">
          <label class="form-label mb-0" for="status">Statut</label>
          <select id="status" class="form-select" [ngModel]="status()" (ngModelChange)="status.set($event); load()">
            <option value="">Tous</option>
            <option value="PENDING">En attente</option>
            <option value="ACCEPTED">Acceptées</option>
            <option value="REFUSED">Refusées</option>
          </select>
        </div>
        <div class="col-auto">
          <label class="form-label mb-0" for="from">Déposées du</label>
          <input id="from" type="date" class="form-control" [ngModel]="from()" (ngModelChange)="from.set($event); load()" />
        </div>
        <div class="col-auto">
          <label class="form-label mb-0" for="to">au</label>
          <input id="to" type="date" class="form-control" [ngModel]="to()" (ngModelChange)="to.set($event); load()" />
        </div>
        <div class="col-auto">
          <button class="btn btn-outline-primary" (click)="load()">Actualiser</button>
        </div>
      </div>

      @if (message()) {
        <div class="alert" [class.alert-success]="ok()" [class.alert-danger]="!ok()">{{ message() }}</div>
      }

      <table class="table align-middle">
        <thead>
          <tr><th>Référence</th><th>Client</th><th>Montant</th><th>Durée</th><th>Canal</th><th>Déposée le</th><th>Statut</th><th>Décision</th></tr>
        </thead>
        <tbody>
          @for (r of requests(); track r.reference) {
            <tr>
              <td><code>{{ r.reference }}</code></td>
              <td>{{ r.customerUsername }}</td>
              <td>{{ r.amount | number: '1.0-2' }} MAD</td>
              <td>{{ r.durationMonths }} mois</td>
              <td><span class="badge text-bg-light">{{ r.channel }}</span></td>
              <td>{{ r.createdAt | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>
                <span class="badge" [class.text-bg-warning]="r.status === 'PENDING'" [class.text-bg-success]="r.status === 'ACCEPTED'" [class.text-bg-danger]="r.status === 'REFUSED'">{{ label(r.status) }}</span>
              </td>
              <td style="min-width: 280px">
                @if (r.status === 'PENDING') {
                  <input class="form-control form-control-sm mb-1" placeholder="Motif (obligatoire)" [ngModel]="reasons()[r.reference] ?? ''" (ngModelChange)="setReason(r.reference, $event)" />
                  <button class="btn btn-success btn-sm me-1" (click)="decide(r, 'ACCEPTED')">Accepter</button>
                  <button class="btn btn-danger btn-sm" (click)="decide(r, 'REFUSED')">Refuser</button>
                } @else {
                  <small>{{ r.decisionReason }} <span class="text-muted">({{ r.decidedBy }}, {{ r.decidedAt | date: 'dd/MM HH:mm' }})</span></small>
                }
              </td>
            </tr>
          } @empty {
            <tr><td colspan="8" class="text-muted">Aucune demande.</td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
})
export class AdvisorRequests {
  private readonly api = inject(CreditApi);

  requests = signal<CreditRequest[]>([]);
  status = signal<CreditStatus | ''>('');
  from = signal('');
  to = signal('');
  reasons = signal<Record<string, string | undefined>>({});
  message = signal('');
  ok = signal(true);

  constructor() {
    this.load();
  }

  label(status: CreditStatus): string {
    return STATUS_LABELS[status];
  }

  load(): void {
    this.api.search(this.status(), this.from(), this.to()).subscribe({
      next: (list) => this.requests.set(list),
      error: () => this.fail('Impossible de charger les demandes.'),
    });
  }

  setReason(reference: string, value: string): void {
    this.reasons.update((r) => ({ ...r, [reference]: value }));
  }

  decide(request: CreditRequest, decision: 'ACCEPTED' | 'REFUSED'): void {
    const reason = (this.reasons()[request.reference] ?? '').trim();
    if (!reason) {
      this.fail('Le motif est obligatoire.');
      return;
    }
    this.api.decide(request.reference, decision, reason).subscribe({
      next: () => {
        this.ok.set(true);
        this.message.set(`Demande ${request.reference} traitée.`);
        this.load();
      },
      error: (e: HttpErrorResponse) => this.fail(e.error?.detail ?? 'La décision a échoué.'),
    });
  }

  private fail(text: string): void {
    this.ok.set(false);
    this.message.set(text);
  }
}
