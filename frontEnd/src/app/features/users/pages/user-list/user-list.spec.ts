import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { UserList } from './user-list';

const student = { id: 3, role: 'STUDENT', fullName: 'Ahmed Samir', email: 's@x.com', phone: null, active: true };

describe('UserList', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(UserList);
    fixture.componentRef.setInput('role', 'STUDENT');
    fixture.componentRef.setInput('singular', 'طالب');
    fixture.componentRef.setInput('plural', 'الطلاب');
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    const el = fixture.nativeElement as HTMLElement;
    const flushList = (rows: unknown[] = [student]) => {
      http.expectOne((r) => r.url === '/api/admin/users' && r.params.get('role') === 'STUDENT').flush(rows);
      fixture.detectChanges();
    };
    const button = (text: string) =>
      Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === text) as HTMLButtonElement;
    const type = (id: string, value: string) => {
      const input = el.querySelector(`#${id}`) as HTMLInputElement;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    return { fixture, http, el, flushList, button, type };
  }

  it('shows the users returned by the API', () => {
    const { el, http, flushList } = setup();
    flushList();
    expect(el.textContent).toContain('Ahmed Samir');
    expect(el.textContent).toContain('s@x.com');
    http.verify();
  });

  it('shows a permission message on 403', () => {
    const { fixture, http, el } = setup();
    http.expectOne((r) => r.url === '/api/admin/users').flush('no', { status: 403, statusText: 'Forbidden' });
    fixture.detectChanges();
    expect(el.querySelector('.alert')?.textContent).toContain('صلاحية');
  });

  it('edits a user and reloads the list', () => {
    const { fixture, http, el, flushList, button, type } = setup();
    flushList();

    button('تعديل').click();
    fixture.detectChanges();
    expect((el.querySelector('#e-name') as HTMLInputElement).value).toBe('Ahmed Samir');

    type('e-name', 'Ahmed Updated');
    (el.querySelector('form.inner') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const req = http.expectOne('/api/admin/users/3');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ fullName: 'Ahmed Updated', email: 's@x.com', phone: undefined });
    req.flush({ ...student, fullName: 'Ahmed Updated' });
    flushList([{ ...student, fullName: 'Ahmed Updated' }]);

    expect(el.textContent).toContain('Ahmed Updated');
    expect(el.textContent).toContain('تم حفظ التعديلات');
    http.verify();
  });

  it('resets a password', () => {
    const { fixture, http, el, flushList, button, type } = setup();
    flushList();

    button('كلمة السر').click();
    fixture.detectChanges();
    type('p-new', 'newPassword99');
    (el.querySelector('form.inner') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const req = http.expectOne('/api/admin/users/3/password');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ password: 'newPassword99' });
    req.flush(null);
    flushList();
    expect(el.textContent).toContain('تم تغيير كلمة السر');
    http.verify();
  });

  it('refuses a short new password without calling the API', () => {
    const { fixture, http, el, flushList, button, type } = setup();
    flushList();

    button('كلمة السر').click();
    fixture.detectChanges();
    type('p-new', '123');
    (el.querySelector('form.inner') as HTMLFormElement).dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    http.expectNone('/api/admin/users/3/password');
    expect(el.textContent).toContain('8 أحرف على الأقل');
    http.verify();
  });

  it('deactivates a user from the row', () => {
    const { http, el, flushList, button } = setup();
    flushList();

    button('تعطيل').click();
    const req = http.expectOne('/api/admin/users/3/active');
    expect(req.request.body).toEqual({ active: false });
    req.flush({ ...student, active: false });
    flushList([{ ...student, active: false }]);

    expect(el.textContent).toContain('تم تعطيل Ahmed Samir');
    expect(el.textContent).toContain('موقوف');
    http.verify();
  });

  it('asks for confirmation before deleting and then deletes', () => {
    const { fixture, http, el, flushList, button } = setup();
    flushList();

    button('حذف').click();
    fixture.detectChanges();
    http.expectNone('/api/admin/users/3');
    expect(el.textContent).toContain('نهائيًا');

    button('نعم، احذف').click();
    const req = http.expectOne('/api/admin/users/3');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
    flushList([]);

    expect(el.textContent).toContain('تم حذف Ahmed Samir');
    http.verify();
  });

  it('explains that a user with records cannot be deleted (409)', () => {
    const { fixture, http, el, flushList, button } = setup();
    flushList();

    button('حذف').click();
    fixture.detectChanges();
    button('نعم، احذف').click();
    http.expectOne('/api/admin/users/3').flush('x', { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();

    expect(el.querySelector('.alert')?.textContent).toContain('عطّل الحساب');
    http.verify();
  });

  it('lists, links and unlinks the parents of a student', () => {
    const { fixture, http, el, flushList, button } = setup();
    flushList();

    button('أولياء الأمور').click();
    http.expectOne('/api/admin/students/3/parents').flush([{ id: 4, fullName: 'Father One', email: 'f1@x.com' }]);
    http
      .expectOne((r) => r.url === '/api/admin/users' && r.params.get('role') === 'PARENT')
      .flush([
        { id: 4, role: 'PARENT', fullName: 'Father One', email: 'f1@x.com', phone: null, active: true },
        { id: 5, role: 'PARENT', fullName: 'Mother Two', email: 'm2@x.com', phone: null, active: true },
      ]);
    fixture.detectChanges();

    expect(el.querySelector('.parent-list')?.textContent).toContain('Father One');
    const options = Array.from(el.querySelectorAll('select option')).map((o) => o.textContent?.trim());
    expect(options).toContain('Mother Two');
    expect(options).not.toContain('Father One');

    const select = el.querySelector('select[aria-label="اختر ولي أمر"]') as HTMLSelectElement;
    select.value = '5';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    button('ربط').click();

    const link = http.expectOne('/api/admin/parent-links');
    expect(link.request.body).toEqual({ parentId: 5, studentId: 3 });
    link.flush(null);
    http.expectOne('/api/admin/students/3/parents').flush([]);
    http.expectOne((r) => r.url === '/api/admin/users' && r.params.get('role') === 'PARENT').flush([]);
    fixture.detectChanges();

    http.verify();
  });

  it('unlinks a parent', () => {
    const { fixture, http, flushList, button } = setup();
    flushList();

    button('أولياء الأمور').click();
    http.expectOne('/api/admin/students/3/parents').flush([{ id: 4, fullName: 'Father One', email: 'f1@x.com' }]);
    http.expectOne((r) => r.url === '/api/admin/users' && r.params.get('role') === 'PARENT').flush([]);
    fixture.detectChanges();

    button('فك الربط').click();
    const req = http.expectOne('/api/admin/parent-links/4/3');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
    http.expectOne('/api/admin/students/3/parents').flush([]);
    http.expectOne((r) => r.url === '/api/admin/users' && r.params.get('role') === 'PARENT').flush([]);
    http.verify();
  });
});
