import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ExamDetail, ExamRequest, MyResult, Results, StartView, StudentExamRow, TeacherExamRow } from './exam.model';

@Injectable({ providedIn: 'root' })
export class ExamsService {
  private readonly http = inject(HttpClient);

  list(classroomId: number): Observable<TeacherExamRow[]> {
    return this.http.get<TeacherExamRow[]>(`/api/classrooms/${classroomId}/exams`);
  }

  create(classroomId: number, body: ExamRequest): Observable<{ id: number }> {
    return this.http.post<{ id: number }>(`/api/classrooms/${classroomId}/exams`, body);
  }

  detail(id: number): Observable<ExamDetail> {
    return this.http.get<ExamDetail>(`/api/exams/${id}`);
  }

  update(id: number, body: ExamRequest): Observable<void> {
    return this.http.put<void>(`/api/exams/${id}`, body);
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`/api/exams/${id}`);
  }

  results(id: number): Observable<Results> {
    return this.http.get<Results>(`/api/exams/${id}/results`);
  }

  start(id: number): Observable<StartView> {
    return this.http.post<StartView>(`/api/exams/${id}/start`, {});
  }

  saveAnswers(attemptId: number, answers: { questionId: number; optionId: number | null }[], submit: boolean): Observable<void> {
    return this.http.put<void>(`/api/attempts/${attemptId}/answers`, { answers, submit });
  }

  myResult(examId: number): Observable<MyResult> {
    return this.http.get<MyResult>(`/api/exams/${examId}/result`);
  }

  forStudent(studentId: number): Observable<StudentExamRow[]> {
    return this.http.get<StudentExamRow[]>(`/api/students/${studentId}/exams`);
  }
}
