import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Injectable, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { LoginResponse, Session, isTokenExpired, userIdFromToken } from './session';

const STORAGE_KEY = 'nebras.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));
  private readonly state = signal<Session | null>(this.load());

  readonly session = this.state.asReadonly();
  readonly isLoggedIn = computed(() => this.state() !== null);
  readonly userId = computed(() => {
    const token = this.state()?.token;
    return token ? userIdFromToken(token) : null;
  });

  get token(): string | null {
    return this.state()?.token ?? null;
  }

  login(email: string, password: string): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>('/api/auth/login', { email: email.trim(), password })
      .pipe(tap((res) => this.save(res)));
  }

  logout(): void {
    this.state.set(null);
    if (this.isBrowser) {
      try {
        localStorage.removeItem(STORAGE_KEY);
      } catch {
        /* التخزين غير متاح */
      }
    }
  }

  private save(session: Session): void {
    this.state.set(session);
    if (this.isBrowser) {
      try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
      } catch {
        /* التخزين غير متاح: تبقى الجلسة في الذاكرة فقط */
      }
    }
  }

  private load(): Session | null {
    if (!this.isBrowser) return null;
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      const session = JSON.parse(raw) as Session;
      return session.token && !isTokenExpired(session.token) ? session : null;
    } catch {
      return null;
    }
  }
}
