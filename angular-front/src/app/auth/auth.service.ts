import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../environment';

/** Connexion OpenID Connect (Authorization Code + PKCE) avec Keycloak. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak({
    url: environment.keycloak.url,
    realm: environment.keycloak.realm,
    clientId: environment.keycloak.clientId,
  });

  readonly authenticated = signal(false);
  readonly username = signal('');
  readonly roles = signal<string[]>([]);

  /** Appele au demarrage (provideAppInitializer) : redirige vers Keycloak si non connecte. */
  async init(): Promise<void> {
    const ok = await this.keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    this.authenticated.set(ok);
    this.readToken();
  }

  /** Jeton valide pour au moins 30 s (renouvele si besoin). */
  async freshToken(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
      this.readToken();
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token ?? '';
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role);
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }

  private readToken(): void {
    const token = this.keycloak.tokenParsed as
      | { preferred_username?: string; realm_access?: { roles?: string[] } }
      | undefined;
    this.username.set(token?.preferred_username ?? '');
    this.roles.set(token?.realm_access?.roles ?? []);
  }
}
