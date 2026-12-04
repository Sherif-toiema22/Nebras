import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { currentMonth } from '../../ratings/rating.model';
import { MonthlyPodium } from './monthly-podium';

describe('MonthlyPodium', () => {
  function setup(body: object) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(MonthlyPodium);
    fixture.componentRef.setInput('studentId', 3);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne((r) => r.url === '/api/students/3/top' && r.params.get('month') === currentMonth()).flush(body);
    fixture.detectChanges();
    return { el: fixture.nativeElement as HTMLElement, http };
  }

  it('shows the podium with medals and the student own place', () => {
    const { el, http } = setup({
      month: currentMonth(),
      podium: [
        { rank: 1, fullName: 'Sara Ali', score: 100 },
        { rank: 2, fullName: 'Omar Hassan', score: 90 },
        { rank: 3, fullName: 'Nour Adel', score: 80 },
      ],
      me: { rank: 4, score: 40 },
      rankedCount: 5,
    });

    expect(el.querySelectorAll('.podium li')).toHaveLength(3);
    expect(el.textContent).toContain('🥇');
    expect(el.textContent).toContain('Sara Ali');
    expect(el.textContent).toContain('ترتيبك: 4 من 5');
    http.verify();
  });

  it('says so when the student has not been rated yet', () => {
    const { el, http } = setup({
      month: currentMonth(),
      podium: [{ rank: 1, fullName: 'Sara Ali', score: 100 }],
      me: null,
      rankedCount: 1,
    });
    expect(el.textContent).toContain('لم يُقيَّم هذا الشهر بعد');
    http.verify();
  });

  it('says the ranking is not announced when nobody is rated', () => {
    const { el, http } = setup({ month: currentMonth(), podium: [], me: null, rankedCount: 0 });
    expect(el.textContent).toContain('لم يُعلَن ترتيب هذا الشهر بعد');
    http.verify();
  });
});
