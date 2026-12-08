import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, inject, signal } from '@angular/core';
import { AuthService } from '../../../../core/auth/auth.service';
import { MyResult, StartView, StudentExamRow } from '../../exam.model';
import { ExamsService } from '../../exams.service';
import { StudentExamList } from '../../student-exam-list/student-exam-list';

/** صفحة امتحانات الطالب: القائمة، وحل الامتحان بعداد تنازلي، ثم النتيجة. */
@Component({
  imports: [StudentExamList],
  selector: 'app-my-exams',
  styleUrl: './my-exams.scss',
  templateUrl: './my-exams.html',
})
export class MyExams implements OnDestroy {
  private readonly api = inject(ExamsService);
  protected readonly studentId = inject(AuthService).userId();

  protected readonly attempt = signal<StartView | null>(null);
  protected readonly examTitle = signal('');
  protected readonly chosen = signal<Record<number, number | null>>({});
  protected readonly remaining = signal(0);
  protected readonly result = signal<MyResult | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly busy = signal(false);
  protected readonly listKey = signal(0);
  private timer: ReturnType<typeof setInterval> | null = null;
  private examId: number | null = null;

  ngOnDestroy(): void {
    this.stop();
  }

  protected begin(row: StudentExamRow): void {
    this.error.set(null);
    this.result.set(null);
    this.examId = row.id;
    this.busy.set(true);
    this.api.start(row.id).subscribe({
      next: (view) => {
        this.busy.set(false);
        this.load(view, row.title);
      },
      error: (e: unknown) => {
        this.busy.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected pick(questionId: number, optionId: number): void {
    this.chosen.update((c) => ({ ...c, [questionId]: optionId }));
    this.save(false);
  }

  protected submit(): void {
    if (!confirm('تسليم الامتحان؟ لن تستطيع تعديل الإجابات بعدها.')) return;
    this.save(true);
  }

  protected close(): void {
    this.stop();
    this.attempt.set(null);
    this.result.set(null);
    this.listKey.update((k) => k + 1);
  }

  protected formatRemaining(): string {
    const s = Math.max(0, this.remaining());
    const m = Math.floor(s / 60);
    return `${String(m).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
  }

  private load(view: StartView, title: string): void {
    this.examTitle.set(title);
    if (view.submitted) {
      this.showResult();
      return;
    }
    this.attempt.set(view);
    this.chosen.set(Object.fromEntries(view.answers.map((a) => [a.questionId, a.optionId])));
    this.tick(view);
  }

  /** العداد من الخادم: إن وصل صفر نطلب الحالة من جديد، فيغلقها الخادم ويعرض النتيجة. */
  private tick(view: StartView): void {
    this.stop();
    const deadline = view.deadline ? new Date(view.deadline).getTime() : 0;
    const update = () => {
      const left = Math.round((deadline - Date.now()) / 1000);
      this.remaining.set(left);
      if (left <= 0) {
        this.stop();
        this.expire();
      }
    };
    update();
    this.timer = setInterval(update, 1000);
  }

  private expire(): void {
    if (this.examId === null) return;
    this.api.start(this.examId).subscribe({
      next: (view) => (view.submitted ? this.showResult() : this.load(view, this.examTitle())),
      error: () => this.showResult(),
    });
  }

  private save(submit: boolean): void {
    const view = this.attempt();
    if (!view || this.busy()) return;
    const answers = view.questions.map((q) => ({ questionId: q.id, optionId: this.chosen()[q.id] ?? null }));
    this.busy.set(true);
    this.api.saveAnswers(view.attemptId, answers, submit).subscribe({
      next: () => {
        this.busy.set(false);
        if (submit) {
          this.stop();
          this.showResult();
        }
      },
      error: (e: unknown) => {
        this.busy.set(false);
        if (e instanceof HttpErrorResponse && e.status === 409) {
          this.expire();
        } else {
          this.error.set(this.messageFor(e));
        }
      },
    });
  }

  private showResult(): void {
    this.attempt.set(null);
    this.stop();
    if (this.examId === null) return;
    this.api.myResult(this.examId).subscribe({
      next: (r) => this.result.set(r),
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  private stop(): void {
    if (this.timer !== null) clearInterval(this.timer);
    this.timer = null;
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 409) return err.error?.message ?? 'الامتحان غير متاح الآن.';
      if (err.status === 403) return 'ليست لديك صلاحية لهذا الامتحان.';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. إجاباتك المحفوظة سليمة، حاول مرة أخرى.';
    }
    return 'حدث خطأ غير متوقع.';
  }
}
