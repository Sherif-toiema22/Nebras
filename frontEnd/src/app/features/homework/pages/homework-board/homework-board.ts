import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable } from 'rxjs';
import { ClassroomSummary, todayLocal } from '../../../classrooms/classroom.model';
import { ClassroomsService } from '../../../classrooms/classrooms.service';
import { HomeworkItem, addDays, formatDue } from '../../homework.model';
import { HomeworkService } from '../../homework.service';
import { HomeworkSheet } from '../homework-sheet/homework-sheet';

/** لوحة الواجبات للمعلم: نشر وتعديل وحذف ونسخ، وفتح كشف كل واجب. */
@Component({
  imports: [ReactiveFormsModule, HomeworkSheet],
  selector: 'app-homework-board',
  styleUrl: './homework-board.scss',
  templateUrl: './homework-board.html',
})
export class HomeworkBoard {
  private readonly classroomsApi = inject(ClassroomsService);
  private readonly api = inject(HomeworkService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly formatDue = formatDue;

  protected readonly classrooms = signal<ClassroomSummary[]>([]);
  protected readonly classroomId = signal<number | null>(null);
  protected readonly items = signal<HomeworkItem[]>([]);
  protected readonly openedId = signal<number | null>(null);

  protected readonly loadingClassrooms = signal(true);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly notice = signal<string | null>(null);

  protected readonly showForm = signal(false);
  protected readonly editing = signal<HomeworkItem | null>(null);
  protected readonly saving = signal(false);
  protected readonly deleting = signal<HomeworkItem | null>(null);

  protected readonly form = this.fb.group({
    title: ['', [Validators.required, Validators.maxLength(150)]],
    details: ['', [Validators.maxLength(2000)]],
    dueDate: ['', [Validators.required]],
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
    this.openedId.set(null);
    this.closeForm();
    this.items.set([]);
    if (id !== null) this.reload();
  }

  // ---------- نشر وتعديل ونسخ ----------

  protected newHomework(): void {
    this.editing.set(null);
    this.form.reset({ title: '', details: '', dueDate: addDays(todayLocal(), 1) });
    this.showForm.set(true);
    this.notice.set(null);
    this.error.set(null);
  }

  protected edit(h: HomeworkItem): void {
    this.editing.set(h);
    this.form.reset({ title: h.title, details: h.details ?? '', dueDate: h.dueDate });
    this.showForm.set(true);
    this.notice.set(null);
    this.error.set(null);
  }

  /** نسخ واجب (مثلًا واجب الأسبوع الماضي): نفس النص وموعد بعد أسبوع، ويُراجع قبل النشر. */
  protected copy(h: HomeworkItem): void {
    this.editing.set(null);
    this.form.reset({ title: h.title, details: h.details ?? '', dueDate: addDays(h.dueDate, 7) });
    this.showForm.set(true);
    this.notice.set(null);
    this.error.set(null);
  }

  protected closeForm(): void {
    this.showForm.set(false);
    this.editing.set(null);
  }

  protected submit(): void {
    const classroomId = this.classroomId();
    if (classroomId === null || this.saving()) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    const body = this.form.getRawValue();
    const editing = this.editing();
    const call: Observable<unknown> = editing ? this.api.update(editing.id, body) : this.api.create(classroomId, body);
    call.subscribe({
      next: () => {
        this.saving.set(false);
        this.notice.set(editing ? 'تم حفظ التعديل.' : 'تم نشر الواجب وإشعار أولياء الأمور.');
        this.closeForm();
        this.reload();
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  // ---------- فتح وحذف ----------

  protected open(h: HomeworkItem): void {
    this.openedId.set(this.openedId() === h.id ? null : h.id);
  }

  protected askDelete(h: HomeworkItem): void {
    this.deleting.set(h);
    this.notice.set(null);
    this.error.set(null);
  }

  protected confirmDelete(): void {
    const h = this.deleting();
    if (!h || this.saving()) return;
    this.saving.set(true);
    this.api.remove(h.id).subscribe({
      next: () => {
        this.saving.set(false);
        this.deleting.set(null);
        if (this.openedId() === h.id) this.openedId.set(null);
        this.notice.set(`تم حذف الواجب "${h.title}" وكل حالات التسليم المرتبطة به.`);
        this.reload();
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected reload(): void {
    const id = this.classroomId();
    if (id === null) return;
    this.loading.set(true);
    this.api.list(id).subscribe({
      next: (list) => {
        this.items.set(list);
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
      if (err.status === 404) return 'الواجب غير موجود (ربما حُذف). حدّث الصفحة.';
      if (err.status === 400) return 'تحقق من البيانات (العنوان مطلوب، والموعد تاريخ صحيح).';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
