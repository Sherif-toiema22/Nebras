import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { roleGuard } from './auth.guard';

describe('roleGuard', () => {
  function run(role: string | undefined, roles: string[]) {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { session: () => (role ? { role } : null) } }],
    });
    const route = { data: { roles } } as unknown as ActivatedRouteSnapshot;
    return TestBed.runInInjectionContext(() => roleGuard(route, {} as RouterStateSnapshot));
  }

  it('allows a role that is listed', () => {
    expect(run('ADMIN', ['ADMIN', 'TEACHER'])).toBe(true);
  });

  it('redirects a role that is not listed to the dashboard', () => {
    const result = run('PARENT', ['ADMIN']);
    expect(result instanceof UrlTree).toBe(true);
    expect(String(result)).toBe('/dashboard');
  });

  it('redirects when there is no session', () => {
    expect(run(undefined, ['ADMIN']) instanceof UrlTree).toBe(true);
  });
});
