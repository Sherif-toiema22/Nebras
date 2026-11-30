import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AttendanceSheet } from './attendance-sheet';

describe('AttendanceSheet', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(AttendanceSheet);
    fixture.detectChanges();
    http
      .expectOne('/api/classrooms')
      .flush([{ id: 1, name: '3/2', teacherId: 2, teacherName: 'Mr Mohamed', studentCount: 2 }]);
    // فصل واحد فقط، فيُختار تلقائيًا ويُطلب كشفه
    http.expectOne((r) => r.url === '/api/classrooms/1/attendance').flush([
      { studentId: 3, fullName: 'Ahmed Samir', status: null, note: null },
      { studentId: 6, fullName: 'Sara Ali', status: 'PRESENT', note: null },
    ]);
    fixture.detectChanges();
    return { fixture, http, el: fixture.nativeElement as HTMLElement };
  }

  it('lists the students of the only classroom', () => {
    const { el, http } = setup();
    expect(el.textContent).toContain('Ahmed Samir');
    expect(el.textContent).toContain('Sara Ali');
    http.verify();
  });

  it('posts only the marked students and shows how many parents were notified', () => {
    const { fixture, http, el } = setup();

    (el.querySelector('.row .seg-btn.absent') as HTMLButtonElement).click(); // Ahmed => غائب
    fixture.detectChanges();
    (el.querySelector('.primary') as HTMLButtonElement).click();

    const req = http.expectOne('/api/attendance');
    expect(req.request.body.classroomId).toBe(1);
    expect(req.request.body.records).toEqual([
      { studentId: 3, status: 'ABSENT' },
      { studentId: 6, status: 'PRESENT' },
    ]);
    req.flush({ saved: 2, parentsNotified: 1 });
    fixture.detectChanges();

    expect(el.querySelector('.notice')?.textContent).toContain('تم إشعار 1');
    http.verify();
  });

  it('does not allow saving before any change', () => {
    const { el, http } = setup();
    expect((el.querySelector('.primary') as HTMLButtonElement).disabled).toBe(true);
    http.verify();
  });
});
