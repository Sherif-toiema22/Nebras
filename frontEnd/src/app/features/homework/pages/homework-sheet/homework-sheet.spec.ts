import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { HomeworkSheet } from './homework-sheet';

const row = (id: number, name: string, over: object = {}) => ({
  studentId: id, fullName: name, status: null, grade: null, feedback: null, reminded: false, ...over,
});

describe('HomeworkSheet', () => {
  function setup(rows: object[]) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(HomeworkSheet);
    fixture.componentRef.setInput('homeworkId', 5);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/homework/5').flush({
      id: 5, classroomId: 1, title: 'حل تمارين', details: null, dueDate: '2026-12-08', overdue: false, rows,
    });
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const button = (prefix: string) =>
      Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim().startsWith(prefix)) as HTMLButtonElement;
    const select = (rowIndex: number, selectIndex: number, value: string) => {
      const s = el.querySelectorAll('.row')[rowIndex].querySelectorAll('select')[selectIndex] as HTMLSelectElement;
      s.value = value;
      s.dispatchEvent(new Event('change'));
    };
    return { fixture, http, el, button, select };
  }

  it('marks everyone who has not submitted as submitted, then saves all rows', () => {
    const { fixture, http, el, button } = setup([row(3, 'Ahmed'), row(6, 'Sara', { status: 'LATE' })]);

    button('تسليم الكل').click();
    fixture.detectChanges();
    button('حفظ').click();

    const req = http.expectOne('/api/homework/5/submissions');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body.entries).toEqual([
      { studentId: 3, status: 'SUBMITTED', grade: null, feedback: null },
      { studentId: 6, status: 'LATE', grade: null, feedback: null },
    ]);
    req.flush({ saved: 2, parentsNotified: 0 });
    fixture.detectChanges();

    expect(el.querySelector('.notice')?.textContent).toContain('تم الحفظ');
    http.verify();
  });

  it('sends the grade and a redo request and says how many parents were notified', () => {
    const { fixture, http, el, button, select } = setup([row(3, 'Ahmed', { status: 'SUBMITTED' })]);

    select(0, 1, 'GOOD');
    select(0, 0, 'REDO');
    fixture.detectChanges();
    button('حفظ').click();

    const req = http.expectOne('/api/homework/5/submissions');
    expect(req.request.body.entries[0]).toMatchObject({ studentId: 3, status: 'REDO', grade: 'GOOD' });
    req.flush({ saved: 1, parentsNotified: 1 });
    fixture.detectChanges();

    expect(el.querySelector('.notice')?.textContent).toContain('أُشعر 1');
    http.verify();
  });

  it('drops the grade and feedback of a student who is set back to not submitted', () => {
    const { fixture, http, button, select } = setup([row(3, 'Ahmed', { status: 'SUBMITTED', grade: 'GOOD', feedback: 'جيد' })]);

    select(0, 0, '');
    fixture.detectChanges();
    button('حفظ').click();

    expect(http.expectOne('/api/homework/5/submissions').request.body.entries[0]).toEqual(
      { studentId: 3, status: null, grade: null, feedback: null },
    );
  });

  it('reminds only students who did not submit or must redo, and not twice', () => {
    const { fixture, http, el, button } = setup([
      row(3, 'Ahmed'),
      row(6, 'Sara', { status: 'SUBMITTED' }),
      row(9, 'Omar', { status: 'REDO' }),
      row(12, 'Nour', { reminded: true }),
    ]);

    expect(button('ذكّر ولي الأمر').textContent).toContain('(2)');
    button('ذكّر ولي الأمر').click();

    const req = http.expectOne('/api/homework/5/remind');
    expect(req.request.body).toEqual({ studentIds: [3, 9] });
    req.flush({ sent: 2, skipped: 0 });
    fixture.detectChanges();

    expect(el.querySelector('.notice')?.textContent).toContain('تم تذكير أولياء أمور 2');
    expect(button('ذكّر ولي الأمر').disabled).toBe(true);
    http.verify();
  });

  it('disables save until something changes', () => {
    const { http, button } = setup([row(3, 'Ahmed')]);
    expect(button('حفظ').disabled).toBe(true);
    http.verify();
  });
});
