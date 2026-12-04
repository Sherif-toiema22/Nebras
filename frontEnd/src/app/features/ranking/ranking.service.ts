import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ClassroomTop, StudentTop } from './ranking.model';

@Injectable({ providedIn: 'root' })
export class RankingService {
  private readonly http = inject(HttpClient);

  classroomTop(classroomId: number, month: string): Observable<ClassroomTop> {
    return this.http.get<ClassroomTop>(`/api/classrooms/${classroomId}/top`, { params: new HttpParams().set('month', month) });
  }

  studentTop(studentId: number, month: string): Observable<StudentTop> {
    return this.http.get<StudentTop>(`/api/students/${studentId}/top`, { params: new HttpParams().set('month', month) });
  }
}
