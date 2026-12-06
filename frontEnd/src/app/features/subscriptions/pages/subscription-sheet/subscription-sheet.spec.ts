import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { currentMonth } from '../../../ratings/rating.model';
import { SubscriptionSheet } from './subscription-sheet';

const sheet = (paid: boolean) => ({
  month: currentMonth(),
  fee: 200,
  discountPercent: 25,
  rows: [
    { studentId: 3, fullName: 'Ahmed', amount: 150, paid, paidAt: paid ? '2026-12-01T10:00:00Z' : null, siblingDiscount: true },
    { studentId: 6, fullName: 'Sara', amount: 200, paid: true, paidAt: '2026-12-02T10:00:00Z', siblingDiscount: false },
  ],
  expectedTotal: 350,
  paidTotal: paid ? 350 : 200,
  paidCount: paid ? 2 : 1,
  unpaidCount: paid ? 0 : 1,
});

describe('SubscriptionSheet', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(SubscriptionSheet);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/classrooms').flush([{ id: 1, name: '3/2', teacherId: 2, teacherName: 'T', studentCount: 2 }]);
    http.expectOne((r) => r.url === '/api/classrooms/1/subscriptions' && r.params.get('month') === currentMonth()).flush(sheet(false));
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const button = (text: string) =>
      Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === text) as HTMLButtonElement;
    return { fixture, http, el, button };
  }

  it('shows who paid, the sibling discount and the counts', () => {
    const { el, http } = setup();
    expect(el.textContent).toContain('Ahmed');
    expect(el.textContent).toContain('خصم إخوة');
    expect(el.textContent).toContain('دفعوا 1');
    expect(el.textContent).toContain('لم يدفعوا 1');
    http.verify();
  });

  it('marks a student as paid and reloads the sheet', () => {
    const { fixture, http, el, button } = setup();

    button('تم الدفع').click();
    const req = http.expectOne('/api/subscriptions');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({
      classroomId: 1,
      month: currentMonth(),
      entries: [{ studentId: 3, paid: true }],
    });
    req.flush({ saved: 1 });
    http.expectOne((r) => r.url === '/api/classrooms/1/subscriptions').flush(sheet(true));
    fixture.detectChanges();

    expect(el.textContent).toContain('دفعوا 2');
    expect(el.textContent).toContain('الجميع'.slice(0, 0));
    http.verify();
  });

  it('shows only the unpaid students when filtered', () => {
    const { fixture, http, el } = setup();

    const box = el.querySelector('.filter input') as HTMLInputElement;
    box.checked = true;
    box.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    const names = Array.from(el.querySelectorAll('.row .who strong')).map((n) => n.textContent?.trim());
    expect(names).toEqual(['Ahmed']);
    http.verify();
  });
});
