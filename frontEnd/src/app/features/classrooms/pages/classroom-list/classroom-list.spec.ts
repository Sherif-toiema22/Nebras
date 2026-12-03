import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../../core/auth/auth.service';
import { ClassroomList } from './classroom-list';

const classroom = { id: 1, name: '3/2', teacherId: 2, teacherName: 'Mr Mohamed', studentCount: 0 };
const teacher = { id: 2, role: 'TEACHER', fullName: 'Mr Mohamed', email: 't@x.com', phone: null, active: true };

describe('ClassroomList', () => {
  function setup(role: 'ADMIN' | 'TEACHER') {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { session: () => ({ token: 't', role, name: 'n' }) } },
      ],
    });
    const fixture = TestBed.createComponent(ClassroomList);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    const el = fixture.nativeElement as HTMLElement;
    http.expectOne('/api/classrooms').flush([classroom]);
    if (role === 'ADMIN') {
      http.expectOne((r) => r.url === '/api/admin/users' && r.params.get('role') === 'TEACHER').flush([teacher]);
      http.expectOne((r) => r.url === '/api/admin/users' && r.params.get('role') === 'STUDENT').flush([]);
    }
    fixture.detectChanges();
    const button = (text: string) =>
      Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === text) as HTMLButtonElement | undefined;
    return { fixture, http, el, button };
  }

  it('hides edit and delete from teachers', () => {
    const { button, http } = setup('TEACHER');
    expect(button('تعديل')).toBeUndefined();
    expect(button('حذف')).toBeUndefined();
    http.verify();
  });

  it('renames a classroom and reloads', () => {
    const { fixture, http, el, button } = setup('ADMIN');

    button('تعديل')?.click();
    fixture.detectChanges();
    const name = el.querySelector('#edit-name') as HTMLInputElement;
    expect(name.value).toBe('3/2');
    name.value = '3/3';
    name.dispatchEvent(new Event('input'));
    (el.querySelector('form[aria-label="تعديل الفصل"]') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const req = http.expectOne('/api/admin/classrooms/1');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ name: '3/3', teacherId: 2 });
    req.flush(null);
    http.expectOne('/api/classrooms').flush([{ ...classroom, name: '3/3' }]);
    fixture.detectChanges();

    expect(el.textContent).toContain('3/3');
    expect(el.textContent).toContain('تم حفظ تعديلات الفصل');
    http.verify();
  });

  it('deletes an empty classroom after confirmation', () => {
    const { fixture, http, el, button } = setup('ADMIN');

    button('حذف')?.click();
    fixture.detectChanges();
    http.expectNone('/api/admin/classrooms/1');

    button('نعم، احذف')?.click();
    const req = http.expectOne('/api/admin/classrooms/1');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
    http.expectOne('/api/classrooms').flush([]);
    fixture.detectChanges();

    expect(el.textContent).toContain('تم حذف الفصل 3/2');
    http.verify();
  });

  it('explains that a classroom with students cannot be deleted (409)', () => {
    const { fixture, http, el, button } = setup('ADMIN');

    button('حذف')?.click();
    fixture.detectChanges();
    button('نعم، احذف')?.click();
    http.expectOne('/api/admin/classrooms/1').flush('x', { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();

    expect(el.querySelector('.alert')?.textContent).toContain('فيه طلاب');
    http.verify();
  });
});
