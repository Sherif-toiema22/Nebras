import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { STATUS_LABELS } from '../../../classrooms/classroom.model';
import { StarRating } from '../../../../shared/star-rating/star-rating';
import { StudentHomeworkList } from '../../../homework/student-homework/student-homework';
import { StudentExamList } from '../../../exams/student-exam-list/student-exam-list';
import { MonthlyPodium } from '../../../ranking/monthly-podium/monthly-podium';
import { RatingHistoryItem, currentMonth } from '../../../ratings/rating.model';
import { RatingsService } from '../../../ratings/ratings.service';
import { StudentSubscription, formatMoney } from '../../../subscriptions/subscription.model';
import { SubscriptionsService } from '../../../subscriptions/subscriptions.service';
import { AppNotification, Child, StudentAttendance } from '../../family.model';
import { FamilyService } from '../../family.service';

@Component({
  imports: [StarRating, MonthlyPodium, StudentHomeworkList, StudentExamList],
  selector: 'app-family-home',
  styleUrl: './family-home.scss',
  templateUrl: './family-home.html',
})
export class FamilyHome {
  private readonly api = inject(FamilyService);
  private readonly ratingsApi = inject(RatingsService);
  private readonly subscriptionsApi = inject(SubscriptionsService);

  protected readonly labels = STATUS_LABELS;
  protected readonly Math = Math;

  protected readonly children = signal<Child[]>([]);
  protected readonly selectedId = signal<number | null>(null);
  protected readonly attendance = signal<StudentAttendance | null>(null);
  protected readonly notifications = signal<AppNotification[]>([]);
  protected readonly ratings = signal<RatingHistoryItem[]>([]);
  protected readonly subscription = signal<StudentSubscription | null>(null);
  protected readonly money = formatMoney;

  protected readonly loading = signal(true);
  protected readonly loadingAttendance = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly selected = computed(() => this.children().find((c) => c.id === this.selectedId()) ?? null);
  protected readonly absences = computed(() => this.attendance()?.records.filter((r) => r.status === 'ABSENT').length ?? 0);
  protected readonly lates = computed(() => this.attendance()?.records.filter((r) => r.status === 'LATE').length ?? 0);
  protected readonly unread = computed(() => this.notifications().filter((n) => !n.read).length);

  constructor() {
    this.api.children().subscribe({
      next: (list) => {
        this.children.set(list);
        this.loading.set(false);
        if (list.length > 0) this.select(list[0].id);
      },
      error: (e: unknown) => {
        this.loading.set(false);
        this.error.set(this.messageFor(e));
      },
    });
    this.loadNotifications();
  }

  protected select(id: number): void {
    this.selectedId.set(id);
    this.attendance.set(null);
    this.ratings.set([]);
    this.subscription.set(null);
    this.loadingAttendance.set(true);
    this.subscriptionsApi.forStudent(id, currentMonth()).subscribe({ next: (s) => this.subscription.set(s), error: () => undefined });
    this.ratingsApi.history(id).subscribe({ next: (r) => this.ratings.set(r), error: () => undefined });
    this.api.attendance(id).subscribe({
      next: (a) => {
        this.attendance.set(a);
        this.loadingAttendance.set(false);
      },
      error: (e: unknown) => {
        this.loadingAttendance.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected markRead(n: AppNotification): void {
    if (n.read) return;
    this.api.markRead(n.id).subscribe({
      next: () => this.notifications.update((list) => list.map((x) => (x.id === n.id ? { ...x, read: true } : x))),
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  protected refresh(): void {
    this.error.set(null);
    this.loadNotifications();
    const id = this.selectedId();
    if (id !== null) this.select(id);
  }

  protected formatDay(day: string): string {
    return new Date(`${day}T00:00:00`).toLocaleDateString('ar-EG', { weekday: 'long', day: 'numeric', month: 'long' });
  }

  protected formatMonth(day: string): string {
    return new Date(`${day}T00:00:00`).toLocaleDateString('ar-EG', { month: 'long', year: 'numeric' });
  }

  protected formatTime(iso: string): string {
    return new Date(iso).toLocaleString('ar-EG', { day: 'numeric', month: 'long', hour: 'numeric', minute: '2-digit' });
  }

  private loadNotifications(): void {
    this.api.notifications().subscribe({
      next: (list) => this.notifications.set(list),
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 403) return 'ليست لديك صلاحية لعرض هذه البيانات.';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
