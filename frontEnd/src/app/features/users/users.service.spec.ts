import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { UsersService } from './users.service';

describe('UsersService', () => {
  let http: HttpTestingController;
  let service: UsersService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    service = TestBed.inject(UsersService);
  });

  afterEach(() => http.verify());

  it('lists users by role', () => {
    service.list('STUDENT').subscribe((users) => expect(users.length).toBe(1));
    const req = http.expectOne((r) => r.url === '/api/admin/users');
    expect(req.request.params.get('role')).toBe('STUDENT');
    req.flush([{ id: 3, role: 'STUDENT', fullName: 'Ahmed', email: 's@x.com', phone: null, active: true }]);
  });

  it('creates a user', () => {
    service.create({ role: 'TEACHER', fullName: 'T', email: 't@x.com', password: '12345678' }).subscribe();
    const req = http.expectOne('/api/admin/users');
    expect(req.request.method).toBe('POST');
    expect(req.request.body.role).toBe('TEACHER');
    req.flush({ id: 9 });
  });
});
