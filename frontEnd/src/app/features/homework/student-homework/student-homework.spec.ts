import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { StudentHomeworkList } from './student-homework';

describe('StudentHomeworkList', () => {
  function setup(items: object[]) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(StudentHomeworkList);
    fixture.componentRef.setInput('studentId', 3);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/students/3/homework').flush(items);
    fixture.detectChanges();
    return { el: fixture.nativeElement as HTMLElement, http };
  }

  const hw = (over: object) => ({
    id: 1, title: 'واجب', details: null, dueDate: '2026-12-08', overdue: false, status: null, grade: null, feedback: null, ...over,
  });

  it('shows the status, grade and the teacher feedback', () => {
    const { el, http } = setup([hw({ status: 'SUBMITTED', grade: 'EXCELLENT', feedback: 'شغل رائع' })]);
    expect(el.querySelector('.chip.submitted')).toBeTruthy();
    expect(el.textContent).toContain('ممتاز');
    expect(el.textContent).toContain('شغل رائع');
    http.verify();
  });

  it('flags homework whose time passed without a submission as overdue', () => {
    const { el, http } = setup([hw({ overdue: true }), hw({ id: 2, title: 'لسه', overdue: false })]);
    expect(el.querySelectorAll('li.late')).toHaveLength(1);
    expect(el.textContent).toContain('فات الموعد');
    expect(el.textContent).toContain('لم يُسلَّم');
    http.verify();
  });

  it('treats a redo request after the deadline as late and shows the redo chip', () => {
    const { el, http } = setup([hw({ overdue: true, status: 'REDO', feedback: 'أعد الحل' })]);
    expect(el.querySelectorAll('li.late')).toHaveLength(1);
    expect(el.querySelector('.chip.redo')).toBeTruthy();
    http.verify();
  });

  it('says so when there is no homework', () => {
    const { el, http } = setup([]);
    expect(el.textContent).toContain('لا توجد واجبات');
    http.verify();
  });
});
