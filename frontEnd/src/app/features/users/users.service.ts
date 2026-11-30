import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Role } from '../../core/auth/session';
import { NewUser, UserSummary } from './user.model';

@Injectable({ providedIn: 'root' })
export class UsersService {
  private readonly http = inject(HttpClient);

  list(role: Role): Observable<UserSummary[]> {
    return this.http.get<UserSummary[]>('/api/admin/users', { params: new HttpParams().set('role', role) });
  }

  create(user: NewUser): Observable<{ id: number }> {
    return this.http.post<{ id: number }>('/api/admin/users', user);
  }
}
