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

  /** بعد اختيار الابن يظهر مكوّن أوائل الشهر ويطلب بياناته */
  /** بعد اختيار الابن يُطلب اشتراك الشهر */
  function flushSubscription(http: HttpTestingController, paid = false) {
    http.expectOne((r) => r.url === '/api/students/3/subscription').flush({
      month: '2026-12', amount: 150, paid, paidAt: null, siblingDiscount: true,
    });
  }

  function flushHomework(http: HttpTestingController, items: object[] = []) {
    http.expectOne('/api/students/3/homework').flush(items);
    http.expectOne('/api/students/3/exams').flush([]);
  }

  function flushTop(http: HttpTestingController, body: object = { month: '2026-12', podium: [], me: null, rankedCount: 0 }) {
    http.expectOne((r) => r.url === '/api/students/3/top').flush(body);
  }

  it('shows the child attendance, rating, ranking place and the unread notification', () => {
    const { fixture, http, el } = setup();
    flushSubscription(http);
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
    flushTop(http, {
      month: '2026-12',
      podium: [{ rank: 1, fullName: 'Sara Ali', score: 100 }],
      me: { rank: 2, score: 80 },
      rankedCount: 2,
    });
    flushHomework(http, [
      { id: 1, title: 'حل تمارين', details: null, dueDate: '2026-12-08', overdue: false, status: 'SUBMITTED', grade: 'GOOD', feedback: 'أحسنت' },
    ]);
    fixture.detectChanges();

    expect(el.textContent).toContain('50٪');
    expect(el.textContent).toContain('Ahmed Samir');
    expect(el.querySelector('.chip.absent')).toBeTruthy();
    expect(el.textContent).toContain('1 غير مقروء');
    expect(el.textContent).toContain('4 / 5');
    expect(el.textContent).toContain('ممتاز');
    expect(el.textContent).toContain('Sara Ali');
    expect(el.textContent).toContain('ترتيبك: 2 من 2');
    expect(el.textContent).toContain('لم يُدفع بعد');
    expect(el.textContent).toContain('مع خصم الإخوة');
    expect(el.textContent).toContain('حل تمارين');
    expect(el.textContent).toContain('أحسنت');
    http.verify();
  });

  it('marks a notification as read', () => {
    const { fixture, http, el } = setup();
    flushSubscription(http);
    http.expectOne('/api/students/3/ratings').flush([]);
    http.expectOne('/api/students/3/attendance').flush({ records: [], total: 0, attendancePercent: 100 });
    fixture.detectChanges();
    flushTop(http);
    flushHomework(http);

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
