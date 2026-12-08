import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { QuestionRequest, QuestionView } from './question.model';

@Injectable({ providedIn: 'root' })
export class QuestionsService {
  private readonly http = inject(HttpClient);

  list(filter: { unit?: string; difficulty?: number | null; q?: string }): Observable<QuestionView[]> {
    let params = new HttpParams();
    if (filter.unit) params = params.set('unit', filter.unit);
    if (filter.difficulty) params = params.set('difficulty', filter.difficulty);
    if (filter.q) params = params.set('q', filter.q);
    return this.http.get<QuestionView[]>('/api/questions', { params });
  }

  units(): Observable<string[]> {
    return this.http.get<string[]>('/api/questions/units');
  }

  create(body: QuestionRequest): Observable<{ id: number }> {
    return this.http.post<{ id: number }>('/api/questions', body);
  }

  update(id: number, body: QuestionRequest): Observable<void> {
    return this.http.put<void>(`/api/questions/${id}`, body);
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`/api/questions/${id}`);
  }

  copy(id: number): Observable<{ id: number }> {
    return this.http.post<{ id: number }>(`/api/questions/${id}/copy`, {});
  }
}
