import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { UserList } from './user-list';

describe('UserList', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(UserList);
    fixture.componentRef.setInput('role', 'STUDENT');
    fixture.componentRef.setInput('plural', 'الطلاب');
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    return { fixture, http, el: fixture.nativeElement as HTMLElement };
  }

  it('shows the users returned by the API', () => {
    const { fixture, http, el } = setup();
    http
      .expectOne((r) => r.url === '/api/admin/users' && r.params.get('role') === 'STUDENT')
      .flush([{ id: 3, role: 'STUDENT', fullName: 'Ahmed Samir', email: 's@x.com', phone: null, active: true }]);
    fixture.detectChanges();

    expect(el.textContent).toContain('Ahmed Samir');
    expect(el.textContent).toContain('s@x.com');
  });

  it('shows a permission message on 403', () => {
    const { fixture, http, el } = setup();
    http.expectOne((r) => r.url === '/api/admin/users').flush('no', { status: 403, statusText: 'Forbidden' });
    fixture.detectChanges();

    expect(el.querySelector('.alert')?.textContent).toContain('صلاحية');
  });
});
