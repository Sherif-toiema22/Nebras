import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';
import { isTokenExpired } from './session';

function fakeJwt(expSecondsFromNow: number): string {
  const payload = btoa(
    JSON.stringify({ sub: '1', role: 'ADMIN', exp: Math.floor(Date.now() / 1000) + expSecondsFromNow }),
  );
  return `header.${payload}.signature`;
}

describe('AuthService', () => {
  let http: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => http.verify());

  it('stores the session after a successful login', () => {
    const token = fakeJwt(3600);
    auth.login(' a@x.com ', 'secret').subscribe();
    const req = http.expectOne('/api/auth/login');
    expect(req.request.body).toEqual({ email: 'a@x.com', password: 'secret' });
    req.flush({ token, role: 'ADMIN', name: 'Admin' });

    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.token).toBe(token);
  });

  it('reads the user id from the token subject', () => {
    expect(auth.userId()).toBeNull();
    auth.login('a@x.com', 'secret').subscribe();
    http.expectOne('/api/auth/login').flush({ token: fakeJwt(3600), role: 'STUDENT', name: 'S' });
    expect(auth.userId()).toBe(1);
  });

  it('clears the session on logout', () => {
    auth.login('a@x.com', 'secret').subscribe();
    http.expectOne('/api/auth/login').flush({ token: fakeJwt(3600), role: 'ADMIN', name: 'Admin' });
    auth.logout();

    expect(auth.isLoggedIn()).toBe(false);
    expect(localStorage.getItem('nebras.session')).toBeNull();
  });

  it('detects expired and malformed tokens', () => {
    expect(isTokenExpired(fakeJwt(-10))).toBe(true);
    expect(isTokenExpired(fakeJwt(3600))).toBe(false);
    expect(isTokenExpired('not-a-jwt')).toBe(true);
  });
});
