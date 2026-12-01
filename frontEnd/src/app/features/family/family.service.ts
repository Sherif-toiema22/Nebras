import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AppNotification, Child, StudentAttendance } from './family.model';

@Injectable({ providedIn: 'root' })
export class FamilyService {
  private readonly http = inject(HttpClient);

  children(): Observable<Child[]> {
    return this.http.get<Child[]>('/api/parent/children');
  }

  attendance(studentId: number): Observable<StudentAttendance> {
    return this.http.get<StudentAttendance>(`/api/students/${studentId}/attendance`);
  }

  notifications(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>('/api/notifications');
  }

  markRead(id: number): Observable<void> {
    return this.http.post<void>(`/api/notifications/${id}/read`, {});
  }
}
