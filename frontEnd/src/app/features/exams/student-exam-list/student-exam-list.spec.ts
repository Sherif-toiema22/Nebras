import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { StudentExamList } from './student-exam-list';

describe('StudentExamList', () => {
  function setup(startable: boolean) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(StudentExamList);
    fixture.componentRef.setInput('studentId', 3);
    fixture.componentRef.setInput('startable', startable);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/students/3/exams').flush([
      { id: 1, title: 'امتحان الجبر', opensAt: '2026-12-08T10:00:00Z', closesAt: '2026-12-08T12:00:00Z', durationMinutes: 30,
        status: 'OPEN', myState: 'NOT_STARTED', myScore: null, maxScore: 4 },
      { id: 2, title: 'امتحان قديم', opensAt: '2026-11-01T10:00:00Z', closesAt: '2026-11-01T12:00:00Z', durationMinutes: 30,
        status: 'CLOSED', myState: 'SUBMITTED', myScore: 3, maxScore: 4 },
    ]);
    fixture.detectChanges();
    return { el: fixture.nativeElement as HTMLElement, http, fixture };
  }

  it('shows the score only after submission and the start button only for an open exam when allowed', () => {
    const { el, http } = setup(true);
    expect(el.textContent).toContain('امتحان الجبر');
    expect(el.textContent).toContain('الدرجة 3 من 4');
    const buttons = Array.from(el.querySelectorAll('button')).map((b) => b.textContent?.trim());
    expect(buttons).toEqual(['ابدأ الامتحان']);
    http.verify();
  });

  it('never shows a start button to a parent', () => {
    const { el, http } = setup(false);
    expect(el.querySelectorAll('button')).toHaveLength(0);
    http.verify();
  });
});
