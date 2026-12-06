import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { StudentSubscription, SubscriptionSheet } from './subscription.model';

@Injectable({ providedIn: 'root' })
export class SubscriptionsService {
  private readonly http = inject(HttpClient);

  sheet(classroomId: number, month: string): Observable<SubscriptionSheet> {
    return this.http.get<SubscriptionSheet>(`/api/classrooms/${classroomId}/subscriptions`, {
      params: new HttpParams().set('month', month),
    });
  }

  setPaid(classroomId: number, month: string, studentId: number, paid: boolean): Observable<{ saved: number }> {
    return this.http.put<{ saved: number }>('/api/subscriptions', {
      classroomId,
      month,
      entries: [{ studentId, paid }],
    });
  }

  forStudent(studentId: number, month: string): Observable<StudentSubscription> {
    return this.http.get<StudentSubscription>(`/api/students/${studentId}/subscription`, {
      params: new HttpParams().set('month', month),
    });
  }
}
