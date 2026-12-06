import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  HomeworkDetail,
  HomeworkGrade,
  HomeworkItem,
  HomeworkRequest,
  HomeworkStatus,
  HomeworkSummaryRow,
  RemindResult,
  SaveResult,
  StudentHomework,
} from './homework.model';

export interface SubmissionEntry {
  studentId: number;
  status: HomeworkStatus | null;
  grade: HomeworkGrade | null;
  feedback: string | null;
}

@Injectable({ providedIn: 'root' })
export class HomeworkService {
  private readonly http = inject(HttpClient);

  list(classroomId: number): Observable<HomeworkItem[]> {
    return this.http.get<HomeworkItem[]>(`/api/classrooms/${classroomId}/homework`);
  }

  create(classroomId: number, body: HomeworkRequest): Observable<{ id: number }> {
    return this.http.post<{ id: number }>(`/api/classrooms/${classroomId}/homework`, body);
  }

  update(id: number, body: HomeworkRequest): Observable<void> {
    return this.http.put<void>(`/api/homework/${id}`, body);
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`/api/homework/${id}`);
  }

  detail(id: number): Observable<HomeworkDetail> {
    return this.http.get<HomeworkDetail>(`/api/homework/${id}`);
  }

  save(id: number, entries: SubmissionEntry[]): Observable<SaveResult> {
    return this.http.put<SaveResult>(`/api/homework/${id}/submissions`, { entries });
  }

  remind(id: number, studentIds: number[]): Observable<RemindResult> {
    return this.http.post<RemindResult>(`/api/homework/${id}/remind`, { studentIds });
  }

  forStudent(studentId: number): Observable<StudentHomework[]> {
    return this.http.get<StudentHomework[]>(`/api/students/${studentId}/homework`);
  }

  summary(classroomId: number, month: string): Observable<HomeworkSummaryRow[]> {
    return this.http.get<HomeworkSummaryRow[]>(`/api/classrooms/${classroomId}/homework-summary`, {
      params: new HttpParams().set('month', month),
    });
  }
}
