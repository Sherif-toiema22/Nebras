import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import {
  GRADE_LABELS,
  HomeworkGrade,
  HomeworkRow,
  HomeworkStatus,
  STATUS_LABELS,
  formatDue,
} from '../../homework.model';
import { HomeworkService } from '../../homework.service';

/** كشف حالات الطلاب في واجب واحد: التسليم والتقييم والتذكير. */
@Component({
  selector: 'app-homework-sheet',
  styleUrl: './homework-sheet.scss',
  templateUrl: './homework-sheet.html',
})
export class HomeworkSheet {
  private readonly api = inject(HomeworkService);

  readonly homeworkId = input.required<number>();
  /** يُطلق بعد الحفظ أو التذكير ليحدّث الأب العدّادات */
  readonly changed = output<void>();
  readonly closed = output<void>();

  protected readonly statuses = Object.keys(STATUS_LABELS) as HomeworkStatus[];
  protected readonly grades = Object.keys(GRADE_LABELS) as HomeworkGrade[];
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly gradeLabels = GRADE_LABELS;
  protected readonly formatDue = formatDue;

  protected readonly title = signal('');
  protected readonly dueDate = signal('');
  protected readonly overdue = signal(false);
  protected readonly rows = signal<HomeworkRow[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly dirty = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly notice = signal<string | null>(null);

  protected readonly remindable = computed(() => this.rows().filter((r) => (r.status === null || r.status === 'REDO') && !r.reminded));
  protected readonly notSubmitted = computed(() => this.rows().filter((r) => r.status === null).length);

  constructor() {
    effect(() => this.load(this.homeworkId()));
  }

  protected setStatus(studentId: number, value: string): void {
    this.patch(studentId, { status: (value || null) as HomeworkStatus | null });
  }

  protected setGrade(studentId: number, value: string): void {
    this.patch(studentId, { grade: (value || null) as HomeworkGrade | null });
  }

  protected setFeedback(studentId: number, value: string): void {
    this.patch(studentId, { feedback: value });
  }

  protected markAllSubmitted(): void {
    this.rows.update((rows) => rows.map((r) => (r.status === null ? { ...r, status: 'SUBMITTED' as const } : r)));
    this.touch();
  }

  protected save(): void {
    if (this.saving()) return;
    this.saving.set(true);
    this.error.set(null);
    const entries = this.rows().map((r) => ({
      studentId: r.studentId,
      status: r.status,
      grade: r.status === null ? null : r.grade,
      feedback: r.status === null ? null : r.feedback?.trim() || null,
    }));
    this.api.save(this.homeworkId(), entries).subscribe({
      next: (res) => {
        this.saving.set(false);
        this.dirty.set(false);
        this.notice.set(
          res.parentsNotified > 0 ? `تم الحفظ، وأُشعر ${res.parentsNotified} من أولياء الأمور.` : 'تم الحفظ.',
        );
        this.changed.emit();
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected remind(): void {
    const ids = this.remindable().map((r) => r.studentId);
    if (ids.length === 0 || this.saving()) return;
    this.saving.set(true);
    this.error.set(null);
    this.api.remind(this.homeworkId(), ids).subscribe({
      next: (res) => {
        this.saving.set(false);
        this.notice.set(`تم تذكير أولياء أمور ${res.sent} طالب.`);
        this.rows.update((rows) => rows.map((r) => (ids.includes(r.studentId) ? { ...r, reminded: true } : r)));
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  private patch(studentId: number, change: Partial<HomeworkRow>): void {
    this.rows.update((rows) => rows.map((r) => (r.studentId === studentId ? { ...r, ...change } : r)));
    this.touch();
  }

  private touch(): void {
    this.dirty.set(true);
    this.notice.set(null);
    this.error.set(null);
  }

  private load(id: number): void {
    this.loading.set(true);
    this.error.set(null);
    this.notice.set(null);
    this.dirty.set(false);
    this.api.detail(id).subscribe({
      next: (d) => {
        this.title.set(d.title);
        this.dueDate.set(d.dueDate);
        this.overdue.set(d.overdue);
        this.rows.set(d.rows);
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
      if (err.status === 403) return 'ليست لديك صلاحية على هذا الواجب.';
      if (err.status === 404) return 'الواجب غير موجود (ربما حُذف).';
      if (err.status === 400) return 'تحقق من البيانات (الملاحظة حتى 300 حرف).';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
