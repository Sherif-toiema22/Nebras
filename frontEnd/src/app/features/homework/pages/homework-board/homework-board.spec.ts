import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { todayLocal } from '../../../classrooms/classroom.model';
import { addDays } from '../../homework.model';
import { HomeworkBoard } from './homework-board';

const item = (over: object = {}) => ({
  id: 5, title: 'حل تمارين', details: 'ص 42', dueDate: '2026-12-08', overdue: false, submittedCount: 1, totalStudents: 3, ...over,
});

describe('HomeworkBoard', () => {
  function setup(items: object[] = [item()]) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(HomeworkBoard);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/classrooms').flush([{ id: 1, name: '3/2', teacherId: 2, teacherName: 'T', studentCount: 3 }]);
    http.expectOne('/api/classrooms/1/homework').flush(items);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const button = (text: string) =>
      Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === text) as HTMLButtonElement;
    const type = (id: string, value: string) => {
      const input = el.querySelector(`#${id}`) as HTMLInputElement;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    const submit = (label: string) =>
      (el.querySelector(`form[aria-label="${label}"]`) as HTMLFormElement).dispatchEvent(new Event('submit'));
    return { fixture, http, el, button, type, submit };
  }

  it('lists the homework with the submitted count and the overdue badge', () => {
    const { el, http } = setup([item({ overdue: true })]);
    expect(el.textContent).toContain('حل تمارين');
    expect(el.textContent).toContain('فات الموعد');
    expect(el.querySelector('.count')?.textContent).toContain('1');
    expect(el.querySelector('.count')?.textContent).toContain('3');
    http.verify();
  });

  it('publishes a new homework and tells that parents were notified', () => {
    const { fixture, http, el, button, type, submit } = setup([]);

    button('واجب جديد').click();
    fixture.detectChanges();
    expect((el.querySelector('#dueDate') as HTMLInputElement).value).toBe(addDays(todayLocal(), 1));

    type('title', 'واجب الأسبوع');
    type('details', 'ص 10');
    submit('واجب جديد');

    const req = http.expectOne('/api/classrooms/1/homework');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ title: 'واجب الأسبوع', details: 'ص 10', dueDate: addDays(todayLocal(), 1) });
    req.flush({ id: 9 });
    http.expectOne('/api/classrooms/1/homework').flush([item({ id: 9, title: 'واجب الأسبوع' })]);
    fixture.detectChanges();

    expect(el.textContent).toContain('تم نشر الواجب وإشعار أولياء الأمور');
    http.verify();
  });

  it('refuses a homework without a title', () => {
    const { fixture, http, el, button, submit } = setup([]);
    button('واجب جديد').click();
    fixture.detectChanges();
    submit('واجب جديد');
    fixture.detectChanges();

    http.expectNone('/api/classrooms/1/homework');
    expect(el.textContent).toContain('اكتب عنوان الواجب');
    http.verify();
  });

  it('copies a homework with the same text and a due date one week later', () => {
    const { fixture, http, el, button, submit } = setup();

    button('نسخ').click();
    fixture.detectChanges();
    expect((el.querySelector('#title') as HTMLInputElement).value).toBe('حل تمارين');
    expect((el.querySelector('#dueDate') as HTMLInputElement).value).toBe('2026-12-15');

    submit('واجب جديد');
    const req = http.expectOne('/api/classrooms/1/homework');
    expect(req.request.method).toBe('POST');
    expect(req.request.body.dueDate).toBe('2026-12-15');
    req.flush({ id: 10 });
    http.expectOne('/api/classrooms/1/homework').flush([]);
    http.verify();
  });

  it('edits a homework', () => {
    const { fixture, http, button, type, submit } = setup();

    button('تعديل').click();
    fixture.detectChanges();
    type('title', 'عنوان جديد');
    submit('تعديل واجب');

    const req = http.expectOne('/api/homework/5');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body.title).toBe('عنوان جديد');
    req.flush(null);
    http.expectOne('/api/classrooms/1/homework').flush([item({ title: 'عنوان جديد' })]);
    fixture.detectChanges();
    http.verify();
  });

  it('asks for confirmation before deleting', () => {
    const { fixture, http, el, button } = setup();

    button('حذف').click();
    fixture.detectChanges();
    http.expectNone('/api/homework/5');

    button('نعم، احذف').click();
    const req = http.expectOne('/api/homework/5');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
    http.expectOne('/api/classrooms/1/homework').flush([]);
    fixture.detectChanges();

    expect(el.textContent).toContain('تم حذف الواجب');
    http.verify();
  });

  it('opens the student sheet of a homework', () => {
    const { fixture, http, el, button } = setup();

    button('فتح الكشف').click();
    fixture.detectChanges();
    http.expectOne('/api/homework/5').flush({
      id: 5, classroomId: 1, title: 'حل تمارين', details: null, dueDate: '2026-12-08', overdue: false,
      rows: [{ studentId: 3, fullName: 'Ahmed', status: null, grade: null, feedback: null, reminded: false }],
    });
    fixture.detectChanges();

    expect(el.querySelector('app-homework-sheet')?.textContent).toContain('Ahmed');
    http.verify();
  });
});
