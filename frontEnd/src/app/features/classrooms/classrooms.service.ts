import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ClassroomSummary, SaveAttendanceRequest, SaveAttendanceResult, SheetRow } from './classroom.model';

@Injectable({ providedIn: 'root' })
export class ClassroomsService {
  private readonly http = inject(HttpClient);

  list(): Observable<ClassroomSummary[]> {
    return this.http.get<ClassroomSummary[]>('/api/classrooms');
  }

  create(name: string, teacherId: number): Observable<{ id: number }> {
    return this.http.post<{ id: number }>('/api/admin/classrooms', { name, teacherId });
  }

  update(id: number, name: string, teacherId: number): Observable<void> {
    return this.http.put<void>(`/api/admin/classrooms/${id}`, { name, teacherId });
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`/api/admin/classrooms/${id}`);
  }

  addStudent(classroomId: number, studentId: number): Observable<void> {
    return this.http.post<void>(`/api/admin/classrooms/${classroomId}/students`, { studentId });
  }

  sheet(classroomId: number, day: string): Observable<SheetRow[]> {
    return this.http.get<SheetRow[]>(`/api/classrooms/${classroomId}/attendance`, {
      params: new HttpParams().set('day', day),
    });
  }

  saveAttendance(body: SaveAttendanceRequest): Observable<SaveAttendanceResult> {
    return this.http.post<SaveAttendanceResult>('/api/attendance', body);
  }
}
