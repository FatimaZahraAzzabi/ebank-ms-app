import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../environment';
import {
  AppNotification,
  CreditRequest,
  CreditStats,
  CreditStatus,
  LinkCode,
} from '../model/credit.model';

/** Acces aux API de credit et de notification, via l'API Gateway. */
@Injectable({ providedIn: 'root' })
export class CreditApi {
  private readonly http = inject(HttpClient);
  private readonly credits = `${environment.creditApi}/credits`;

  // ---- Client
  create(amount: number, durationMonths: number): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(this.credits, { amount, durationMonths });
  }

  myRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.credits}/me`);
  }

  linkCode(): Observable<LinkCode> {
    return this.http.post<LinkCode>(`${environment.creditApi}/telegram/link-code`, {});
  }

  myNotifications(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`${environment.notificationApi}/notifications/me`);
  }

  markAsRead(id: number): Observable<AppNotification> {
    return this.http.post<AppNotification>(`${environment.notificationApi}/notifications/${id}/read`, {});
  }

  // ---- Conseiller
  search(status?: CreditStatus | '', from?: string, to?: string): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(this.credits, { params: this.params({ status, from, to }) });
  }

  decide(reference: string, decision: 'ACCEPTED' | 'REFUSED', reason: string): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.credits}/${reference}/decision`, { decision, reason });
  }

  stats(from?: string, to?: string): Observable<CreditStats> {
    return this.http.get<CreditStats>(`${this.credits}/stats`, { params: this.params({ from, to }) });
  }

  private params(values: Record<string, string | undefined>): HttpParams {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(values)) {
      if (value) {
        params = params.set(key, value);
      }
    }
    return params;
  }
}
