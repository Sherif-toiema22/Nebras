import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Login } from './login';

describe('Login', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(Login);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const type = (id: string, value: string) => {
      const input = el.querySelector(`#${id}`) as HTMLInputElement;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    return { fixture, el, type, http: TestBed.inject(HttpTestingController) };
  }

  it('does not call the API with an empty form', () => {
    const { fixture, el, http } = setup();
    (el.querySelector('.submit') as HTMLButtonElement).click();
    fixture.detectChanges();

    http.expectNone('/api/auth/login');
    expect(el.textContent).toContain('اكتب كلمة السر');
  });

  it('shows the too-many-attempts message on 429', () => {
    const { fixture, el, type, http } = setup();
    type('email', 'a@x.com');
    type('password', 'secret');
    (el.querySelector('.submit') as HTMLButtonElement).click();

    http.expectOne('/api/auth/login').flush('x', { status: 429, statusText: 'Too Many Requests' });
    fixture.detectChanges();

    expect(el.querySelector('.alert')?.textContent).toContain('15 دقيقة');
  });

  it('shows the wrong-credentials message on 401', () => {
    const { fixture, el, type, http } = setup();
    type('email', 'a@x.com');
    type('password', 'bad');
    (el.querySelector('.submit') as HTMLButtonElement).click();

    http.expectOne('/api/auth/login').flush('x', { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();

    expect(el.querySelector('.alert')?.textContent).toContain('غير صحيحة');
  });
});
