import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { StarRating } from '../../../../shared/star-rating/star-rating';
import { HomeworkSummaryRow } from '../../../homework/homework.model';
import { HomeworkService } from '../../../homework/homework.service';
import { ClassroomSummary } from '../../../classrooms/classroom.model';
import { ClassroomsService } from '../../../classrooms/classrooms.service';
import { CRITERIA, Criterion, RatingRow, currentMonth, isComplete } from '../../rating.model';
import { RatingsService } from '../../ratings.service';

@Component({
  imports: [StarRating],
  selector: 'app-rating-sheet',
  styleUrl: './rating-sheet.scss',
  templateUrl: './rating-sheet.html',
})
export class RatingSheet {
  private readonly classroomsApi = inject(ClassroomsService);
  private readonly api = inject(RatingsService);
  private readonly homeworkApi = inject(HomeworkService);

  protected readonly criteria = CRITERIA;

  protected readonly classrooms = signal<ClassroomSummary[]>([]);
  protected readonly classroomId = signal<number | null>(null);
  protected readonly month = signal(currentMonth());
  protected readonly rows = signal<RatingRow[]>([]);
  /** اقتراحات نجوم الواجب من نسبة التسليم، بحسب رقم الطالب */
  protected readonly hints = signal<Record<number, HomeworkSummaryRow>>({});

  protected readonly loadingClassrooms = signal(true);
  protected readonly loadingRows = signal(false);
  protected readonly saving = signal(false);
  protected readonly dirty = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly notice = signal<string | null>(null);

  protected readonly completeCount = computed(() => this.rows().filter(isComplete).length);
  protected readonly partialCount = computed(
    () => this.rows().filter((r) => !isComplete(r) && CRITERIA.some((c) => r[c.key] !== null)).length,
  );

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
    this.loadRows();
  }

  protected setMonth(value: string): void {
    if (!value) return;
    this.month.set(value);
    this.loadRows();
  }

  protected rate(studentId: number, key: Criterion, value: number): void {
    this.rows.update((rows) => rows.map((r) => (r.studentId === studentId ? { ...r, [key]: value } : r)));
    this.touch();
  }

  protected applyHint(studentId: number, stars: number): void {
    this.rate(studentId, 'homework', stars);
  }

  protected setNote(studentId: number, note: string): void {
    this.rows.update((rows) => rows.map((r) => (r.studentId === studentId ? { ...r, note } : r)));
    this.touch();
  }

  protected save(): void {
    const classroomId = this.classroomId();
    if (classroomId === null || this.saving()) return;
    if (this.partialCount() > 0) {
      this.error.set('أكمل المعايير الأربعة للطلاب المميّزين، أو أزل تقييمهم الناقص قبل الحفظ.');
      return;
    }
    const entries = this.rows()
      .filter(isComplete)
      .map((r) => ({
        studentId: r.studentId,
        commitment: r.commitment as number,
        participation: r.participation as number,
        homework: r.homework as number,
        behavior: r.behavior as number,
        note: r.note?.trim() || undefined,
      }));
    if (entries.length === 0) {
      this.error.set('قيّم طالبًا واحدًا على الأقل (المعايير الأربعة) قبل الحفظ.');
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    this.api.save({ classroomId, month: this.month(), entries }).subscribe({
      next: (res) => {
        this.saving.set(false);
        this.dirty.set(false);
        this.notice.set(`تم حفظ تقييم ${res.saved} طالب.`);
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected isIncomplete(r: RatingRow): boolean {
    return !isComplete(r) && CRITERIA.some((c) => r[c.key] !== null);
  }

  private touch(): void {
    this.dirty.set(true);
    this.notice.set(null);
    this.error.set(null);
  }

  private loadRows(): void {
    const id = this.classroomId();
    this.rows.set([]);
    this.dirty.set(false);
    this.notice.set(null);
    this.error.set(null);
    if (id === null) return;
    this.loadingRows.set(true);
    this.hints.set({});
    this.homeworkApi.summary(id, this.month()).subscribe({
      next: (list) => this.hints.set(Object.fromEntries(list.map((s) => [s.studentId, s]))),
      error: () => undefined,
    });
    this.api.sheet(id, this.month()).subscribe({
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
      if (err.status === 400) return 'تحقق من البيانات (الشهر أو قيم النجوم).';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
