import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { ClassroomSummary } from '../../../classrooms/classroom.model';
import { ClassroomsService } from '../../../classrooms/classrooms.service';
import { currentMonth } from '../../../ratings/rating.model';
import { SubscriptionRow, SubscriptionSheet as Sheet, formatMoney } from '../../subscription.model';
import { SubscriptionsService } from '../../subscriptions.service';

@Component({
  selector: 'app-subscription-sheet',
  styleUrl: './subscription-sheet.scss',
  templateUrl: './subscription-sheet.html',
})
export class SubscriptionSheet {
  private readonly classroomsApi = inject(ClassroomsService);
  private readonly api = inject(SubscriptionsService);

  protected readonly money = formatMoney;

  protected readonly classrooms = signal<ClassroomSummary[]>([]);
  protected readonly classroomId = signal<number | null>(null);
  protected readonly month = signal(currentMonth());
  protected readonly sheet = signal<Sheet | null>(null);
  protected readonly onlyUnpaid = signal(false);

  protected readonly loadingClassrooms = signal(true);
  protected readonly loading = signal(false);
  protected readonly busyId = signal<number | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly visibleRows = computed(() => {
    const rows = this.sheet()?.rows ?? [];
    return this.onlyUnpaid() ? rows.filter((r) => !r.paid) : rows;
  });

  constructor() {
    this.classroomsApi.list().subscribe({
      next: (list) => {
        this.classrooms.set(list);
        this.loadingClassrooms.set(false);
        if (list.length === 1) this.selectClassroom(list[0].id);
      },
      error: (e: unknown) => {
        this.loadingClassrooms.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected selectClassroom(id: number | null): void {
    this.classroomId.set(id);
    this.load();
  }

  protected setMonth(value: string): void {
    if (!value) return;
    this.month.set(value);
    this.load();
  }

  protected formatPaidAt(iso: string | null): string {
    return iso ? new Date(iso).toLocaleDateString('ar-EG', { day: 'numeric', month: 'long' }) : '';
  }

  protected toggle(row: SubscriptionRow): void {
    const classroomId = this.classroomId();
    if (classroomId === null || this.busyId() !== null) return;
    this.busyId.set(row.studentId);
    this.error.set(null);
    this.api.setPaid(classroomId, this.month(), row.studentId, !row.paid).subscribe({
      next: () => {
        this.busyId.set(null);
        this.reload();
      },
      error: (e: unknown) => {
        this.busyId.set(null);
        this.error.set(this.messageFor(e));
      },
    });
  }

  private load(): void {
    this.sheet.set(null);
    this.error.set(null);
    if (this.classroomId() === null) return;
    this.loading.set(true);
    this.reload();
  }

  private reload(): void {
    const id = this.classroomId();
    if (id === null) return;
    this.api.sheet(id, this.month()).subscribe({
      next: (s) => {
        this.sheet.set(s);
        this.loading.set(false);
      },
      error: (e: unknown) => {
        this.loading.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 403) return 'ليست لديك صلاحية على هذا الفصل.';
      if (err.status === 400) return 'تحقق من الشهر المختار.';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
