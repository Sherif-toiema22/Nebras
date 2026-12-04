import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Role } from '../../core/auth/session';
import { Child } from '../family/family.model';
import { NewUser, ParentOfStudent, UpdateUser, UserSummary } from './user.model';

@Injectable({ providedIn: 'root' })
export class UsersService {
  private readonly http = inject(HttpClient);

  list(role: Role): Observable<UserSummary[]> {
    return this.http.get<UserSummary[]>('/api/admin/users', { params: new HttpParams().set('role', role) });
  }

  update(id: number, body: UpdateUser): Observable<UserSummary> {
    return this.http.put<UserSummary>(`/api/admin/users/${id}`, body);
  }

  resetPassword(id: number, password: string): Observable<void> {
    return this.http.put<void>(`/api/admin/users/${id}/password`, { password });
  }

  setActive(id: number, active: boolean): Observable<UserSummary> {
    return this.http.put<UserSummary>(`/api/admin/users/${id}/active`, { active });
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`/api/admin/users/${id}`);
  }

  parentsOf(studentId: number): Observable<ParentOfStudent[]> {
    return this.http.get<ParentOfStudent[]>(`/api/admin/students/${studentId}/parents`);
  }

  childrenOf(parentId: number): Observable<Child[]> {
    return this.http.get<Child[]>(`/api/admin/parents/${parentId}/children`);
  }

  linkParent(parentId: number, studentId: number): Observable<void> {
    return this.http.post<void>('/api/admin/parent-links', { parentId, studentId });
  }

  unlinkParent(parentId: number, studentId: number): Observable<void> {
    return this.http.delete<void>(`/api/admin/parent-links/${parentId}/${studentId}`);
  }

  create(user: NewUser): Observable<{ id: number }> {
    return this.http.post<{ id: number }>('/api/admin/users', user);
  }
}
