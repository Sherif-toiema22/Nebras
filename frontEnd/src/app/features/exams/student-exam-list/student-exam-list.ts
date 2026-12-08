import { Component, effect, inject, input, output, signal } from '@angular/core';
import { STATUS_AR, StudentExamRow, formatWhen } from '../exam.model';
import { ExamsService } from '../exams.service';

/** امتحانات طالب: للطالب (مع زر البدء) ولولي الأمر (للعرض فقط). */
@Component({
  selector: 'app-student-exam-list',
  styleUrl: './student-exam-list.scss',
  templateUrl: './student-exam-list.html',
})
export class StudentExamList {
  private readonly api = inject(ExamsService);

  readonly studentId = input.required<number>();
  readonly startable = input(false);
  /** تغيير القيمة يعيد تحميل القائمة */
  readonly key = input(0);
  readonly start = output<StudentExamRow>();

  protected readonly statusAr = STATUS_AR;
  protected readonly when = formatWhen;
  protected readonly items = signal<StudentExamRow[]>([]);
  protected readonly loading = signal(true);

  constructor() {
    effect(() => {
      const id = this.studentId();
      this.key();
      this.loading.set(true);
      this.api.forStudent(id).subscribe({
        next: (list) => {
          this.items.set(list);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
    });
  }

  protected stateAr(s: string): string {
    return ({ NOT_STARTED: 'لم يبدأ', IN_PROGRESS: 'بدأ ولم يسلّم', SUBMITTED: 'سلّم' } as Record<string, string>)[s] ?? s;
  }
}
