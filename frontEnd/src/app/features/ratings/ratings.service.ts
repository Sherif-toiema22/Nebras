import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { RatingHistoryItem, RatingRow, SaveRatingsRequest } from './rating.model';

@Injectable({ providedIn: 'root' })
export class RatingsService {
  private readonly http = inject(HttpClient);

  sheet(classroomId: number, month: string): Observable<RatingRow[]> {
    return this.http.get<RatingRow[]>(`/api/classrooms/${classroomId}/ratings`, {
      params: new HttpParams().set('month', month),
    });
  }

  save(body: SaveRatingsRequest): Observable<{ saved: number }> {
    return this.http.put<{ saved: number }>('/api/ratings', body);
  }

  history(studentId: number): Observable<RatingHistoryItem[]> {
    return this.http.get<RatingHistoryItem[]>(`/api/students/${studentId}/ratings`);
  }
}
