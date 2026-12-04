import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable } from 'rxjs';
import { Role } from '../../../../core/auth/session';
import { Child } from '../../../family/family.model';
import { ParentOfStudent, UserSummary } from '../../user.model';
import { UsersService } from '../../users.service';

type ActionKind = 'edit' | 'password' | 'delete' | 'parents' | 'children';
type Context = 'load' | 'create' | 'edit' | 'password' | 'delete' | 'active' | 'parents';

/** صفحة واحدة تخدم الطلاب والمدرسين وأولياء الأمور؛ الدور يصلها من بيانات المسار (data.role). */
@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-user-list',
  styleUrl: './user-list.scss',
  templateUrl: './user-list.html',
})
export class UserList {
  private readonly api = inject(UsersService);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly role = input.required<Role>();
  readonly singular = input('مستخدم');
  readonly plural = input('المستخدمون');

  protected readonly users = signal<UserSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly query = signal('');
  protected readonly notice = signal<string | null>(null);

  // إضافة
  protected readonly showForm = signal(false);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);

  // إجراء على مستخدم واحد (تعديل / كلمة سر / حذف / أولياء الأمور)
  protected readonly action = signal<{ kind: ActionKind; user: UserSummary } | null>(null);
  protected readonly busy = signal(false);
  protected readonly actionError = signal<string | null>(null);
  protected readonly parents = signal<ParentOfStudent[]>([]);
  protected readonly allParents = signal<UserSummary[]>([]);
  protected readonly parentToLink = signal<number | null>(null);
  protected readonly children = signal<Child[]>([]);
  protected readonly allStudents = signal<UserSummary[]>([]);
  protected readonly studentToLink = signal<number | null>(null);

  protected readonly filtered = computed(() => {
    const q = this.query().trim().toLowerCase();
    if (!q) return this.users();
    return this.users().filter(
      (u) => u.fullName.toLowerCase().includes(q) || u.email.toLowerCase().includes(q) || (u.phone ?? '').includes(q),
    );
  });

  protected readonly availableParents = computed(() => {
    const linked = new Set(this.parents().map((p) => p.id));
    return this.allParents().filter((p) => p.active && !linked.has(p.id));
  });

  protected readonly availableStudents = computed(() => {
    const linked = new Set(this.children().map((c) => c.id));
    return this.allStudents().filter((s) => s.active && !linked.has(s.id));
  });

  protected readonly form = this.fb.group({
    fullName: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });

  protected readonly editForm = this.fb.group({
    fullName: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
  });

  protected readonly passwordForm = this.fb.group({
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });

  constructor() {
    effect(() => {
      this.role();
      this.close();
      this.reload();
    });
  }

  // ---------- إضافة ----------

  protected toggleForm(): void {
    this.showForm.update((v) => !v);
    this.formError.set(null);
  }

  protected save(): void {
    if (this.saving()) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.formError.set(null);
    const v = this.form.getRawValue();
    this.api
      .create({ role: this.role(), fullName: v.fullName, email: v.email, password: v.password, phone: v.phone || undefined })
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.form.reset();
          this.showForm.set(false);
          this.notice.set(`تمت إضافة ${this.singular()} بنجاح.`);
          this.reload();
        },
        error: (err: unknown) => {
          this.saving.set(false);
          this.formError.set(this.messageFor(err, 'create'));
        },
      });
  }

  // ---------- إجراءات على مستخدم ----------

  protected open(kind: ActionKind, user: UserSummary): void {
    this.action.set({ kind, user });
    this.actionError.set(null);
    this.notice.set(null);
    if (kind === 'edit') {
      this.editForm.reset({ fullName: user.fullName, email: user.email, phone: user.phone ?? '' });
    } else if (kind === 'password') {
      this.passwordForm.reset();
    } else if (kind === 'parents') {
      this.loadParents(user.id);
    } else if (kind === 'children') {
      this.loadChildren(user.id);
    }
  }

  protected close(): void {
    this.action.set(null);
    this.actionError.set(null);
    this.parents.set([]);
    this.parentToLink.set(null);
    this.children.set([]);
    this.studentToLink.set(null);
  }

  protected saveEdit(): void {
    const current = this.action();
    if (!current || this.busy()) return;
    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }
    const v = this.editForm.getRawValue();
    this.run(
      this.api.update(current.user.id, { fullName: v.fullName, email: v.email, phone: v.phone || undefined }),
      'edit',
      'تم حفظ التعديلات.',
    );
  }

  protected savePassword(): void {
    const current = this.action();
    if (!current || this.busy()) return;
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }
    this.run(this.api.resetPassword(current.user.id, this.passwordForm.getRawValue().password), 'password', 'تم تغيير كلمة السر.');
  }

  protected confirmDelete(): void {
    const current = this.action();
    if (!current || this.busy()) return;
    this.run(this.api.remove(current.user.id), 'delete', `تم حذف ${current.user.fullName}.`);
  }

  protected toggleActive(user: UserSummary): void {
    if (this.busy()) return;
    this.notice.set(null);
    this.run(
      this.api.setActive(user.id, !user.active),
      'active',
      user.active ? `تم تعطيل ${user.fullName}.` : `تم تفعيل ${user.fullName}.`,
      false,
    );
  }

  private run(call: Observable<unknown>, ctx: Context, message: string, closeAfter = true): void {
    this.busy.set(true);
    this.actionError.set(null);
    call.subscribe({
      next: () => {
        this.busy.set(false);
        this.notice.set(message);
        if (closeAfter) this.close();
        this.reload();
      },
      error: (err: unknown) => {
        this.busy.set(false);
        this.actionError.set(this.messageFor(err, ctx));
      },
    });
  }

  // ---------- أولياء أمور الطالب ----------

  protected linkParent(): void {
    const current = this.action();
    const parentId = this.parentToLink();
    if (!current || parentId === null || this.busy()) return;
    this.busy.set(true);
    this.actionError.set(null);
    this.api.linkParent(parentId, current.user.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.parentToLink.set(null);
        this.loadParents(current.user.id);
      },
      error: (err: unknown) => {
        this.busy.set(false);
        this.actionError.set(this.messageFor(err, 'parents'));
      },
    });
  }

  protected unlinkParent(parent: ParentOfStudent): void {
    const current = this.action();
    if (!current || this.busy()) return;
    this.busy.set(true);
    this.actionError.set(null);
    this.api.unlinkParent(parent.id, current.user.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.loadParents(current.user.id);
      },
      error: (err: unknown) => {
        this.busy.set(false);
        this.actionError.set(this.messageFor(err, 'parents'));
      },
    });
  }

  // ---------- أبناء ولي الأمر ----------

  protected linkStudent(): void {
    const current = this.action();
    const studentId = this.studentToLink();
    if (!current || studentId === null || this.busy()) return;
    this.busy.set(true);
    this.actionError.set(null);
    this.api.linkParent(current.user.id, studentId).subscribe({
      next: () => {
        this.busy.set(false);
        this.studentToLink.set(null);
        this.loadChildren(current.user.id);
      },
      error: (err: unknown) => {
        this.busy.set(false);
        this.actionError.set(this.messageFor(err, 'parents'));
      },
    });
  }

  protected unlinkChild(child: Child): void {
    const current = this.action();
    if (!current || this.busy()) return;
    this.busy.set(true);
    this.actionError.set(null);
    this.api.unlinkParent(current.user.id, child.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.loadChildren(current.user.id);
      },
      error: (err: unknown) => {
        this.busy.set(false);
        this.actionError.set(this.messageFor(err, 'parents'));
      },
    });
  }

  private loadChildren(parentId: number): void {
    this.api.childrenOf(parentId).subscribe({
      next: (list) => this.children.set(list),
      error: (err: unknown) => this.actionError.set(this.messageFor(err, 'parents')),
    });
    this.api.list('STUDENT').subscribe({
      next: (list) => this.allStudents.set(list),
      error: () => undefined,
    });
  }

  private loadParents(studentId: number): void {
    this.api.parentsOf(studentId).subscribe({
      next: (list) => this.parents.set(list),
      error: (err: unknown) => this.actionError.set(this.messageFor(err, 'parents')),
    });
    this.api.list('PARENT').subscribe({
      next: (list) => this.allParents.set(list),
      error: () => undefined,
    });
  }

  private reload(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.api.list(this.role()).subscribe({
      next: (list) => {
        this.users.set(list);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.users.set([]);
        this.loading.set(false);
        this.loadError.set(this.messageFor(err, 'load'));
      },
    });
  }

  private messageFor(err: unknown, ctx: Context): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 409) {
        if (ctx === 'delete')
          return 'لا يمكن الحذف لوجود سجلات مرتبطة (حضور أو تقييم أو فصول). عطّل الحساب بدلًا من حذفه.';
        return 'هذا البريد الإلكتروني مستخدم من قبل.';
      }
      if (err.status === 404) return 'العنصر غير موجود (ربما حُذف). حدّث الصفحة.';
      if (err.status === 403) return 'ليست لديك صلاحية لهذه العملية.';
      if (err.status === 400) {
        if (ctx === 'active' || ctx === 'delete') return 'لا يمكن تنفيذ هذه العملية على حسابك أنت أو على حساب مدير.';
        if (ctx === 'parents') return 'الطالب غير مسجل في فصل. أضفه إلى فصل أولًا ثم اربطه.';
        return 'تأكد من صحة البيانات (كلمة السر 8 أحرف على الأقل).';
      }
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
