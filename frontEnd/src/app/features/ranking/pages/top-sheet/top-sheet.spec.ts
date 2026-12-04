import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { currentMonth } from '../../../ratings/rating.model';
import { TopSheet } from './top-sheet';

describe('TopSheet', () => {
  it('shows the podium, the full table and who has not been rated', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(TopSheet);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);

    http.expectOne('/api/classrooms').flush([{ id: 1, name: '3/2', teacherId: 2, teacherName: 'T', studentCount: 3 }]);
    http.expectOne((r) => r.url === '/api/classrooms/1/top' && r.params.get('month') === currentMonth()).flush({
      month: currentMonth(),
      ranked: [
        { rank: 1, studentId: 3, fullName: 'Ahmed', score: 100, commitment: 5, participation: 5, homework: 5, behavior: 5 },
        { rank: 2, studentId: 6, fullName: 'Sara', score: 80, commitment: 4, participation: 4, homework: 4, behavior: 4 },
      ],
      unrated: [{ studentId: 9, fullName: 'Omar' }],
    });
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelectorAll('.podium li')).toHaveLength(2);
    expect(el.querySelectorAll('tbody tr')).toHaveLength(2);
    expect(el.textContent).toContain('لم يُقيَّموا بعد (1)');
    expect(el.textContent).toContain('Omar');
    http.verify();
  });
});
