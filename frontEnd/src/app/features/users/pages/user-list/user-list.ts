import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Role } from '../../../../core/auth/session';
import { UserSummary } from '../../user.model';
import { UsersService } from '../../users.service';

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
  protected readonly showForm = signal(false);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly notice = signal<string | null>(null);

  protected readonly filtered = computed(() => {
    const q = this.query().trim().toLowerCase();
    if (!q) return this.users();
    return this.users().filter(
      (u) => u.fullName.toLowerCase().includes(q) || u.email.toLowerCase().includes(q) || (u.phone ?? '').includes(q),
    );
  });

  protected readonly form = this.fb.group({
    fullName: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });

  constructor() {
    effect(() => {
      this.role();
      this.reload();
    });
  }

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
          this.formError.set(this.messageFor(err));
        },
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
        this.loadError.set(this.messageFor(err));
      },
    });
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 409) return 'هذا البريد الإلكتروني مستخدم من قبل.';
      if (err.status === 403) return 'ليست لديك صلاحية لهذه العملية.';
      if (err.status === 400) return 'تأكد من صحة البيانات (كلمة السر 8 أحرف على الأقل).';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
