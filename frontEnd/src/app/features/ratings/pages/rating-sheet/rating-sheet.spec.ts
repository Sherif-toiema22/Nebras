import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { currentMonth } from '../../rating.model';
import { RatingSheet } from './rating-sheet';

describe('RatingSheet', () => {
  function setup(rows: unknown[], summary: unknown[] = []) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(RatingSheet);
    fixture.detectChanges();
    http.expectOne('/api/classrooms').flush([{ id: 1, name: '3/2', teacherId: 2, teacherName: 'T', studentCount: 2 }]);
    http.expectOne((r) => r.url === '/api/classrooms/1/homework-summary' && r.params.get('month') === currentMonth()).flush(summary);
    http.expectOne((r) => r.url === '/api/classrooms/1/ratings' && r.params.get('month') === currentMonth()).flush(rows);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const rowEl = (i: number) => el.querySelectorAll('.row')[i] as HTMLElement;
    const star = (row: number, criterion: number, n: number) =>
      (rowEl(row).querySelectorAll('.criterion')[criterion].querySelectorAll('.star')[n - 1]) as HTMLButtonElement;
    return { fixture, http, el, rowEl, star };
  }

  const empty = (id: number, name: string) => ({
    studentId: id, fullName: name, commitment: null, participation: null, homework: null, behavior: null, note: null,
  });

  it('loads the sheet of the only classroom for the current month', () => {
    const { el, http } = setup([empty(3, 'Ahmed'), empty(6, 'Sara')]);
    expect(el.textContent).toContain('Ahmed');
    expect(el.textContent).toContain('Sara');
    expect((el.querySelector('.primary') as HTMLButtonElement).disabled).toBe(true);
    http.verify();
  });

  it('saves only the students rated on all four criteria', () => {
    const { fixture, http, el, star } = setup([empty(3, 'Ahmed'), empty(6, 'Sara')]);

    [4, 5, 3, 4].forEach((value, criterion) => star(0, criterion, value).click());
    fixture.detectChanges();
    (el.querySelector('.primary') as HTMLButtonElement).click();

    const req = http.expectOne('/api/ratings');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body.month).toBe(currentMonth());
    expect(req.request.body.entries).toEqual([
      { studentId: 3, commitment: 4, participation: 5, homework: 3, behavior: 4, note: undefined },
    ]);
    req.flush({ saved: 1 });
    fixture.detectChanges();

    expect(el.querySelector('.notice')?.textContent).toContain('تم حفظ تقييم 1');
    http.verify();
  });

  it('refuses to save a student rated on only some criteria', () => {
    const { fixture, http, el, star } = setup([empty(3, 'Ahmed')]);

    star(0, 0, 4).click();
    fixture.detectChanges();
    (el.querySelector('.primary') as HTMLButtonElement).click();
    fixture.detectChanges();

    http.expectNone('/api/ratings');
    expect(el.querySelector('.alert')?.textContent).toContain('أكمل المعايير الأربعة');
    http.verify();
  });

  it('suggests the homework stars from the submission rate and applies them on click', () => {
    const { fixture, http, el, rowEl } = setup(
      [empty(3, 'Ahmed')],
      [{ studentId: 3, fullName: 'Ahmed', submitted: 7, total: 9, suggestedStars: 3 }],
    );

    const hint = rowEl(0).querySelector('.hint') as HTMLButtonElement;
    expect(hint.textContent).toContain('مقترح ★3');
    expect(hint.textContent).toContain('7/9');

    hint.click();
    fixture.detectChanges();

    const homeworkStars = rowEl(0).querySelectorAll('.criterion')[2].querySelectorAll('.star.on');
    expect(homeworkStars).toHaveLength(3);
    expect((el.querySelector('.primary') as HTMLButtonElement).disabled).toBe(false);
    http.verify();
  });

  it('shows no hint when no homework was due in the month', () => {
    const { rowEl, http } = setup(
      [empty(3, 'Ahmed')],
      [{ studentId: 3, fullName: 'Ahmed', submitted: 0, total: 0, suggestedStars: null }],
    );
    expect(rowEl(0).querySelector('.hint')).toBeNull();
    http.verify();
  });
});

