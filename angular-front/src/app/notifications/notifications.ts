import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CreditApi } from '../services/credit-api';
import { AppNotification } from '../model/credit.model';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe],
  template: `
    <div class="container py-4">
      <div class="d-flex justify-content-between align-items-center">
        <h3>Mes notifications</h3>
        <button class="btn btn-outline-primary btn-sm" (click)="load()">Actualiser</button>
      </div>
      @if (error()) {
        <div class="alert alert-danger mt-3">{{ error() }}</div>
      }
      <div class="list-group mt-3">
        @for (n of notifications(); track n.id) {
          <div class="list-group-item d-flex justify-content-between align-items-start" [class.fw-bold]="!n.readByCustomer">
            <div>
              <div>{{ n.message }}</div>
              <small class="text-muted">{{ n.createdAt | date: 'dd/MM/yyyy HH:mm:ss' }}</small>
            </div>
            @if (!n.readByCustomer) {
              <button class="btn btn-sm btn-outline-secondary" (click)="read(n)">Marquer comme lue</button>
            }
          </div>
        } @empty {
          <div class="list-group-item text-muted">Aucune notification.</div>
        }
      </div>
    </div>
  `,
})
export class Notifications {
  private readonly api = inject(CreditApi);
  notifications = signal<AppNotification[]>([]);
  error = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.api.myNotifications().subscribe({
      next: (list) => {
        this.notifications.set(list);
        this.error.set('');
      },
      error: () => this.error.set('Impossible de charger les notifications.'),
    });
  }

  read(n: AppNotification): void {
    this.api.markAsRead(n.id).subscribe(() => this.load());
  }
}
