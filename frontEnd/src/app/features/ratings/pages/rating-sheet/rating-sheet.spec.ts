import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { currentMonth } from '../../rating.model';
import { RatingSheet } from './rating-sheet';

describe('RatingSheet', () => {
  function setup(rows: unknown[]) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(RatingSheet);
    fixture.detectChanges();
    http.expectOne('/api/classrooms').flush([{ id: 1, name: '3/2', teacherId: 2, teacherName: 'T', studentCount: 2 }]);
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
});
