import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { todayLocal } from './classroom.model';
import { ClassroomsService } from './classrooms.service';

describe('ClassroomsService', () => {
  let http: HttpTestingController;
  let service: ClassroomsService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    service = TestBed.inject(ClassroomsService);
  });

  afterEach(() => http.verify());

  it('requests the attendance sheet for a classroom and day', () => {
    service.sheet(1, '2026-11-30').subscribe();
    const req = http.expectOne((r) => r.url === '/api/classrooms/1/attendance');
    expect(req.request.params.get('day')).toBe('2026-11-30');
    req.flush([]);
  });

  it('posts attendance records', () => {
    service.saveAttendance({ classroomId: 1, day: '2026-11-30', records: [{ studentId: 3, status: 'ABSENT' }] }).subscribe();
    const req = http.expectOne('/api/attendance');
    expect(req.request.method).toBe('POST');
    expect(req.request.body.records[0].status).toBe('ABSENT');
    req.flush({ saved: 1, parentsNotified: 1 });
  });

  it('formats the local date without timezone shifting', () => {
    expect(todayLocal(new Date(2026, 10, 3, 23, 59))).toBe('2026-11-03');
  });
});
