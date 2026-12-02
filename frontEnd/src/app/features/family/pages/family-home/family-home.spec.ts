import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { FamilyHome } from './family-home';

describe('FamilyHome', () => {
  function setup(children: unknown[] = [{ id: 3, fullName: 'Ahmed Samir', classroomId: 1, classroomName: '3/2' }]) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(FamilyHome);
    fixture.detectChanges();
    http.expectOne('/api/parent/children').flush(children);
    http
      .expectOne('/api/notifications')
      .flush([{ id: 1, body: 'غاب Ahmed Samir بتاريخ 2026-11-30', read: false, createdAt: '2026-11-29T22:45:34Z' }]);
    return { fixture, http, el: fixture.nativeElement as HTMLElement };
  }

  it('shows the child attendance and the unread notification', () => {
    const { fixture, http, el } = setup();
    http.expectOne('/api/students/3/ratings').flush([
      { month: '2026-11-01', commitment: 4, participation: 5, homework: 3, behavior: 4, average: 4.0, note: 'ممتاز' },
    ]);
    http.expectOne('/api/students/3/attendance').flush({
      records: [
        { day: '2026-11-30', status: 'ABSENT', note: null },
        { day: '2026-11-29', status: 'PRESENT', note: null },
      ],
      total: 2,
      attendancePercent: 50,
    });
    fixture.detectChanges();

    expect(el.textContent).toContain('50٪');
    expect(el.textContent).toContain('Ahmed Samir');
    expect(el.querySelector('.chip.absent')).toBeTruthy();
    expect(el.textContent).toContain('1 غير مقروء');
    expect(el.textContent).toContain('4 / 5');
    expect(el.textContent).toContain('ممتاز');
    http.verify();
  });

  it('marks a notification as read', () => {
    const { fixture, http, el } = setup();
    http.expectOne('/api/students/3/ratings').flush([]);
    http.expectOne('/api/students/3/attendance').flush({ records: [], total: 0, attendancePercent: 100 });
    fixture.detectChanges();

    (el.querySelector('.notes .ghost') as HTMLButtonElement).click();
    http.expectOne('/api/notifications/1/read').flush(null);
    fixture.detectChanges();

    expect(el.textContent).toContain('0 غير مقروء');
    http.verify();
  });

  it('explains when no student is linked to the parent', () => {
    const { fixture, http, el } = setup([]);
    fixture.detectChanges();

    expect(el.textContent).toContain('لم يُربط حسابك');
    http.verify();
  });
});
