import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CreditApi } from '../services/credit-api';
import { LinkCode } from '../model/credit.model';
import { environment } from '../environment';

/** Association du compte Telegram a l'identite E-Bank, depuis une session authentifiee. */
@Component({
  selector: 'app-telegram-link',
  imports: [DatePipe],
  template: `
    <div class="container py-4" style="max-width: 640px">
      <h3><i class="bi bi-telegram"></i> Associer mon compte Telegram</h3>
      <ol class="mt-3">
        <li>Cliquez sur « Générer un code ».</li>
        <li>Ouvrez le bot <strong>&#64;{{ bot }}</strong> dans Telegram.</li>
        <li>Envoyez-lui le message <code>/link VOTRE_CODE</code>.</li>
        <li>Tapez ensuite <code>/credit</code> pour déposer une demande depuis Telegram.</li>
      </ol>
      <button class="btn btn-primary" (click)="generate()">Générer un code</button>

      @if (code(); as c) {
        <div class="alert alert-info mt-3">
          Code : <strong class="fs-4">{{ c.code }}</strong><br />
          Valable jusqu'à {{ c.expiresAt | date: 'HH:mm:ss' }} — usage unique.<br />
          Message à envoyer : <code>/link {{ c.code }}</code>
        </div>
      }
      @if (error()) {
        <div class="alert alert-danger mt-3">{{ error() }}</div>
      }
    </div>
  `,
})
export class TelegramLink {
  private readonly api = inject(CreditApi);
  protected readonly bot = environment.telegramBot;
  code = signal<LinkCode | null>(null);
  error = signal('');

  generate(): void {
    this.api.linkCode().subscribe({
      next: (c) => {
        this.code.set(c);
        this.error.set('');
      },
      error: () => this.error.set("Impossible de générer le code."),
    });
  }
}
