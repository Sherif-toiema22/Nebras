import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import {
  AttendanceStatus,
  ClassroomSummary,
  SaveAttendanceResult,
  SheetRow,
  STATUS_LABELS,
  todayLocal,
} from '../../../classrooms/classroom.model';
import { ClassroomsService } from '../../../classrooms/classrooms.service';

@Component({
  selector: 'app-attendance-sheet',
  styleUrl: './attendance-sheet.scss',
  templateUrl: './attendance-sheet.html',
})
export class AttendanceSheet {
  private readonly api = inject(ClassroomsService);

  protected readonly statuses: AttendanceStatus[] = ['PRESENT', 'LATE', 'ABSENT'];
  protected readonly labels = STATUS_LABELS;

  protected readonly classrooms = signal<ClassroomSummary[]>([]);
  protected readonly classroomId = signal<number | null>(null);
  protected readonly day = signal(todayLocal());
  protected readonly rows = signal<SheetRow[]>([]);

  protected readonly loadingClassrooms = signal(true);
  protected readonly loadingRows = signal(false);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly result = signal<SaveAttendanceResult | null>(null);
  protected readonly dirty = signal(false);

  protected readonly counts = computed(() => {
    const rows = this.rows();
    const of = (s: AttendanceStatus) => rows.filter((r) => r.status === s).length;
    return {
      present: of('PRESENT'),
      late: of('LATE'),
      absent: of('ABSENT'),
      unmarked: rows.filter((r) => r.status === null).length,
    };
  });

  constructor() {
    this.api.list().subscribe({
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
    this.loadRows();
  }

  protected setDay(value: string): void {
    if (!value) return;
    this.day.set(value);
    this.loadRows();
  }

  protected mark(studentId: number, status: AttendanceStatus): void {
    this.rows.update((rows) => rows.map((r) => (r.studentId === studentId ? { ...r, status } : r)));
    this.dirty.set(true);
    this.result.set(null);
  }

  protected markAllPresent(): void {
    this.rows.update((rows) => rows.map((r) => (r.status === null ? { ...r, status: 'PRESENT' } : r)));
    this.dirty.set(true);
    this.result.set(null);
  }

  protected save(): void {
    const classroomId = this.classroomId();
    if (classroomId === null || this.saving()) return;
    const records = this.rows()
      .filter((r): r is SheetRow & { status: AttendanceStatus } => r.status !== null)
      .map((r) => ({ studentId: r.studentId, status: r.status }));
    if (records.length === 0) {
      this.error.set('سجّل حالة طالب واحد على الأقل قبل الحفظ.');
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    this.api.saveAttendance({ classroomId, day: this.day(), records }).subscribe({
      next: (res) => {
        this.saving.set(false);
        this.dirty.set(false);
        this.result.set(res);
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  private loadRows(): void {
    const id = this.classroomId();
    this.rows.set([]);
    this.dirty.set(false);
    this.result.set(null);
    this.error.set(null);
    if (id === null) return;
    this.loadingRows.set(true);
    this.api.sheet(id, this.day()).subscribe({
      next: (rows) => {
        this.rows.set(rows);
        this.loadingRows.set(false);
      },
      error: (e: unknown) => {
        this.loadingRows.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 403) return 'ليست لديك صلاحية على هذا الفصل.';
      if (err.status === 400) return 'تحقق من البيانات (قد يكون طالب خارج هذا الفصل).';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
