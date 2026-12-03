import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../../core/auth/auth.service';
import { UserSummary } from '../../../users/user.model';
import { UsersService } from '../../../users/users.service';
import { ClassroomSummary, SheetRow, todayLocal } from '../../classroom.model';
import { ClassroomsService } from '../../classrooms.service';

@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-classroom-list',
  styleUrl: './classroom-list.scss',
  templateUrl: './classroom-list.html',
})
export class ClassroomList {
  private readonly api = inject(ClassroomsService);
  private readonly usersApi = inject(UsersService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly isAdmin = inject(AuthService).session()?.role === 'ADMIN';

  protected readonly classrooms = signal<ClassroomSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly notice = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly teachers = signal<UserSummary[]>([]);
  protected readonly students = signal<UserSummary[]>([]);
  protected readonly showForm = signal(false);
  protected readonly saving = signal(false);

  protected readonly selectedId = signal<number | null>(null);
  protected readonly members = signal<SheetRow[]>([]);
  protected readonly membersLoading = signal(false);
  protected readonly selected = computed(() => this.classrooms().find((c) => c.id === this.selectedId()) ?? null);
  protected readonly studentToAdd = signal<number | null>(null);

  protected readonly editing = signal<ClassroomSummary | null>(null);
  protected readonly deleting = signal<ClassroomSummary | null>(null);
  protected readonly busy = signal(false);
  protected readonly editForm = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(80)]],
    teacherId: [0, [Validators.min(1)]],
  });

  protected readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(80)]],
    teacherId: [0, [Validators.min(1)]],
  });

  constructor() {
    this.reload();
    if (this.isAdmin) {
      this.usersApi.list('TEACHER').subscribe({ next: (l) => this.teachers.set(l), error: () => undefined });
      this.usersApi.list('STUDENT').subscribe({ next: (l) => this.students.set(l), error: () => undefined });
    }
  }

  protected toggleForm(): void {
    this.showForm.update((v) => !v);
    this.error.set(null);
  }

  protected create(): void {
    if (this.saving()) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    const { name, teacherId } = this.form.getRawValue();
    this.api.create(name.trim(), Number(teacherId)).subscribe({
      next: () => {
        this.saving.set(false);
        this.form.reset({ name: '', teacherId: 0 });
        this.showForm.set(false);
        this.notice.set('تم إنشاء الفصل.');
        this.reload();
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected startEdit(c: ClassroomSummary): void {
    this.deleting.set(null);
    this.error.set(null);
    this.notice.set(null);
    this.editForm.reset({ name: c.name, teacherId: c.teacherId });
    this.editing.set(c);
  }

  protected saveEdit(): void {
    const c = this.editing();
    if (!c || this.busy()) return;
    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    const { name, teacherId } = this.editForm.getRawValue();
    this.api.update(c.id, name.trim(), Number(teacherId)).subscribe({
      next: () => {
        this.busy.set(false);
        this.editing.set(null);
        this.notice.set('تم حفظ تعديلات الفصل.');
        this.reload();
      },
      error: (e: unknown) => {
        this.busy.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected askDelete(c: ClassroomSummary): void {
    this.editing.set(null);
    this.error.set(null);
    this.notice.set(null);
    this.deleting.set(c);
  }

  protected confirmDelete(): void {
    const c = this.deleting();
    if (!c || this.busy()) return;
    this.busy.set(true);
    this.error.set(null);
    this.api.remove(c.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.deleting.set(null);
        if (this.selectedId() === c.id) this.selectedId.set(null);
        this.notice.set(`تم حذف الفصل ${c.name}.`);
        this.reload();
      },
      error: (e: unknown) => {
        this.busy.set(false);
        this.error.set(this.messageFor(e, 'delete'));
      },
    });
  }

  protected cancelPanels(): void {
    this.editing.set(null);
    this.deleting.set(null);
  }

  protected select(id: number): void {
    this.selectedId.set(id);
    this.studentToAdd.set(null);
    this.loadMembers(id);
  }

  protected addStudent(): void {
    const classroomId = this.selectedId();
    const studentId = this.studentToAdd();
    if (classroomId === null || studentId === null) return;
    this.error.set(null);
    this.api.addStudent(classroomId, studentId).subscribe({
      next: () => {
        this.notice.set('تمت إضافة الطالب للفصل.');
        this.studentToAdd.set(null);
        this.loadMembers(classroomId);
        this.reload();
      },
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  private loadMembers(id: number): void {
    this.membersLoading.set(true);
    this.api.sheet(id, todayLocal()).subscribe({
      next: (rows) => {
        this.members.set(rows);
        this.membersLoading.set(false);
      },
      error: (e: unknown) => {
        this.members.set([]);
        this.membersLoading.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  private reload(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.api.list().subscribe({
      next: (list) => {
        this.classrooms.set(list);
        this.loading.set(false);
      },
      error: (e: unknown) => {
        this.loading.set(false);
        this.loadError.set(this.messageFor(e));
      },
    });
  }

  private messageFor(err: unknown, ctx?: 'delete'): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 409 && ctx === 'delete') return 'الفصل فيه طلاب. انقلهم إلى فصل آخر أولًا ثم احذفه.';
      if (err.status === 404) return 'الفصل غير موجود (ربما حُذف). حدّث الصفحة.';
      if (err.status === 403) return 'ليست لديك صلاحية لهذه العملية.';
      if (err.status === 400) return 'تأكد من صحة البيانات (اختر معلمًا للفصل).';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
