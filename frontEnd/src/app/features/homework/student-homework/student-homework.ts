import { Component, effect, inject, input, signal } from '@angular/core';
import { GRADE_LABELS, STATUS_LABELS, StudentHomework, formatDue } from '../homework.model';
import { HomeworkService } from '../homework.service';

/** واجبات طالب: يستخدمها الطالب في صفحته، وولي الأمر لابنه. */
@Component({
  selector: 'app-student-homework',
  styleUrl: './student-homework.scss',
  templateUrl: './student-homework.html',
})
export class StudentHomeworkList {
  private readonly api = inject(HomeworkService);

  readonly studentId = input.required<number>();

  protected readonly statusLabels = STATUS_LABELS;
  protected readonly gradeLabels = GRADE_LABELS;
  protected readonly formatDue = formatDue;

  protected readonly items = signal<StudentHomework[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  constructor() {
    effect(() => {
      const id = this.studentId();
      this.loading.set(true);
      this.error.set(null);
      this.api.forStudent(id).subscribe({
        next: (list) => {
          this.items.set(list);
          this.loading.set(false);
        },
        error: () => {
          this.items.set([]);
          this.loading.set(false);
          this.error.set('تعذّر تحميل الواجبات.');
        },
      });
    });
  }

  /** المتأخر = فات موعده ولم يُسلَّم أو مطلوب إعادته */
  protected isLate(h: StudentHomework): boolean {
    return h.overdue && (h.status === null || h.status === 'REDO');
  }
}
