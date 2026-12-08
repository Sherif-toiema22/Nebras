import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { ClassroomSummary } from '../../../classrooms/classroom.model';
import { ClassroomsService } from '../../../classrooms/classrooms.service';
import { QuestionView } from '../../../questions/question.model';
import { QuestionsService } from '../../../questions/questions.service';
import { ExamRequest, STATUS_AR, TeacherExamRow, Results, formatWhen, fromLocalInput, toLocalInput } from '../../exam.model';
import { ExamsService } from '../../exams.service';

interface Form {
  id: number | null;
  title: string;
  opens: string;
  closes: string;
  duration: number;
  questionIds: number[];
  hasAttempts: boolean;
}

@Component({
  imports: [FormsModule],
  selector: 'app-exam-board',
  styleUrl: './exam-board.scss',
  templateUrl: './exam-board.html',
})
export class ExamBoard {
  private readonly classroomsApi = inject(ClassroomsService);
  private readonly api = inject(ExamsService);
  private readonly bank = inject(QuestionsService);

  protected readonly statusAr = STATUS_AR;
  protected readonly when = formatWhen;

  protected readonly classrooms = signal<ClassroomSummary[]>([]);
  protected readonly classroomId = signal<number | null>(null);
  protected readonly exams = signal<TeacherExamRow[]>([]);
  protected readonly questions = signal<QuestionView[]>([]);
  protected readonly form = signal<Form | null>(null);
  protected readonly results = signal<Results | null>(null);
  protected readonly saving = signal(false);
  protected readonly notice = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly formError = signal<string | null>(null);

  constructor() {
    this.classroomsApi.list().subscribe((list) => {
      this.classrooms.set(list);
      if (list.length === 1) this.selectClassroom(list[0].id);
    });
    this.bank.list({}).subscribe((list) => this.questions.set(list));
  }

  protected selectClassroom(id: number | null): void {
    this.classroomId.set(id);
    this.form.set(null);
    this.results.set(null);
    if (id !== null) this.reload();
  }

  protected newExam(): void {
    const soon = new Date(Date.now() + 60 * 60 * 1000);
    const later = new Date(Date.now() + 3 * 60 * 60 * 1000);
    this.formError.set(null);
    this.form.set({
      id: null, title: '', opens: toLocalInput(soon.toISOString()), closes: toLocalInput(later.toISOString()),
      duration: 30, questionIds: [], hasAttempts: false,
    });
  }

  protected edit(row: TeacherExamRow): void {
    this.api.detail(row.id).subscribe((d) => {
      this.formError.set(null);
      this.form.set({
        id: d.id, title: d.title, opens: toLocalInput(d.opensAt), closes: toLocalInput(d.closesAt),
        duration: d.durationMinutes, questionIds: [...d.questionIds], hasAttempts: d.hasAttempts,
      });
    });
  }

  protected toggleQuestion(id: number, on: boolean): void {
    this.form.update((f) => f && {
      ...f,
      questionIds: on ? [...f.questionIds, id] : f.questionIds.filter((x) => x !== id),
    });
  }

  protected set<K extends keyof Form>(key: K, value: Form[K]): void {
    this.form.update((f) => f && { ...f, [key]: value });
  }

  protected save(): void {
    const f = this.form();
    const classroomId = this.classroomId();
    if (!f || classroomId === null || this.saving()) return;
    if (!f.title.trim()) return this.formError.set('اكتب عنوان الامتحان.');
    if (f.questionIds.length === 0) return this.formError.set('اختر سؤالًا واحدًا على الأقل من بنكك.');
    const body: ExamRequest = {
      title: f.title.trim(),
      opensAt: fromLocalInput(f.opens),
      closesAt: fromLocalInput(f.closes),
      durationMinutes: f.duration,
      questionIds: f.questionIds,
    };
    const call: Observable<unknown> = f.id === null ? this.api.create(classroomId, body) : this.api.update(f.id, body);
    this.saving.set(true);
    this.formError.set(null);
    call.subscribe({
      next: () => {
        this.saving.set(false);
        this.form.set(null);
        this.notice.set(f.id === null ? 'تم إنشاء الامتحان.' : 'تم حفظ التعديل.');
        this.reload();
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.formError.set(this.messageFor(e));
      },
    });
  }

  protected remove(row: TeacherExamRow): void {
    if (!confirm(`حذف الامتحان "${row.title}"؟`)) return;
    this.api.remove(row.id).subscribe({
      next: () => {
        this.notice.set('تم حذف الامتحان.');
        this.reload();
      },
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  protected showResults(row: TeacherExamRow): void {
    this.api.results(row.id).subscribe({
      next: (r) => this.results.set(r),
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  protected stateLabel(state: string): string {
    return ({ NOT_STARTED: 'لم يبدأ', IN_PROGRESS: 'يحل الآن', SUBMITTED: 'سلّم' } as Record<string, string>)[state] ?? state;
  }

  private reload(): void {
    const id = this.classroomId();
    if (id === null) return;
    this.api.list(id).subscribe({
      next: (list) => this.exams.set(list),
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 409) return err.error?.message ?? 'لا يمكن تنفيذ ذلك الآن.';
      if (err.status === 403) return 'ليست لديك صلاحية على هذا الفصل.';
      if (err.status === 400) return 'تحقق من البيانات: النافذة يجب أن تتسع لمدة الحل، والأسئلة من بنكك.';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم.';
    }
    return 'حدث خطأ غير متوقع.';
  }
}
