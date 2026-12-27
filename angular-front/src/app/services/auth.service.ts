import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private keycloak = new Keycloak({
    url: 'http://localhost:8080',
    realm: 'ebank',
    clientId: 'ebank-angular',
  });

  readonly authenticated = signal(false);
  readonly username = signal('');
  readonly fullName = signal('');
  readonly roles = signal<string[]>([]);

  async init(): Promise<void> {
    try {
      const authenticated = await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      });
      this.authenticated.set(authenticated);
      if (authenticated) {
        const parsed = this.keycloak.tokenParsed as Record<string, any> | undefined;
        this.username.set(parsed?.['preferred_username'] ?? '');
        this.fullName.set(parsed?.['name'] ?? parsed?.['preferred_username'] ?? '');
        const realmRoles: string[] = parsed?.['realm_access']?.['roles'] ?? [];
        this.roles.set(realmRoles);
      }
    } catch {
      this.authenticated.set(false);
    }
  }

  login(): void {
    this.keycloak.login({ redirectUri: window.location.origin + '/' });
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin + '/' });
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role);
  }

  async getToken(): Promise<string | undefined> {
    if (!this.authenticated()) {
      return undefined;
    }
    try {
      await this.keycloak.updateToken(30);
    } catch {
      this.login();
      return undefined;
    }
    return this.keycloak.token;
  }
}
