import { HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { QuestionRequest, QuestionView } from '../../question.model';
import { QuestionsService } from '../../questions.service';

interface Draft {
  id: number | null;
  body: string;
  unit: string;
  difficulty: number;
  skill: string;
  explanation: string;
  score: number;
  options: { text: string; correct: boolean }[];
}

const emptyDraft = (): Draft => ({
  id: null, body: '', unit: '', difficulty: 2, skill: '', explanation: '', score: 1,
  options: [
    { text: '', correct: true },
    { text: '', correct: false },
    { text: '', correct: false },
    { text: '', correct: false },
  ],
});

/** بنك أسئلة المدرس: يرى أسئلته فقط. */
@Component({
  imports: [FormsModule],
  selector: 'app-question-bank',
  styleUrl: './question-bank.scss',
  templateUrl: './question-bank.html',
})
export class QuestionBank {
  private readonly api = inject(QuestionsService);

  protected readonly questions = signal<QuestionView[]>([]);
  protected readonly units = signal<string[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly notice = signal<string | null>(null);

  protected readonly filter = { unit: '', difficulty: null as number | null, q: '' };
  protected readonly draft = signal<Draft | null>(null);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);

  constructor() {
    this.reload();
  }

  protected applyFilter(): void {
    this.reload();
  }

  protected newQuestion(): void {
    this.formError.set(null);
    this.draft.set(emptyDraft());
  }

  protected edit(q: QuestionView): void {
    this.formError.set(null);
    this.draft.set({
      id: q.id,
      body: q.body,
      unit: q.unit ?? '',
      difficulty: q.difficulty ?? 2,
      skill: q.skill ?? '',
      explanation: q.explanation ?? '',
      score: q.score,
      options: q.options.map((o) => ({ text: o.text, correct: o.correct })),
    });
  }

  protected closeDraft(): void {
    this.draft.set(null);
  }

  /** اختيار الصحيح بالراديو: يجعل الباقي غير صحيح */
  protected markCorrect(index: number): void {
    this.draft.update((d) => d && { ...d, options: d.options.map((o, i) => ({ ...o, correct: i === index })) });
  }

  protected setBody(body: string): void {
    this.draft.update((d) => d && { ...d, body });
  }

  protected setOption(index: number, text: string): void {
    this.draft.update((d) => d && { ...d, options: d.options.map((o, i) => (i === index ? { ...o, text } : o)) });
  }

  protected addOption(): void {
    this.draft.update((d) => d && d.options.length < 6 ? { ...d, options: [...d.options, { text: '', correct: false }] } : d);
  }

  protected removeOption(index: number): void {
    this.draft.update((d) => {
      if (!d || d.options.length <= 2) return d;
      const options = d.options.filter((_, i) => i !== index);
      if (!options.some((o) => o.correct)) options[0] = { ...options[0], correct: true };
      return { ...d, options };
    });
  }

  protected save(): void {
    const d = this.draft();
    if (!d || this.saving()) return;
    const body: QuestionRequest = {
      body: d.body.trim(),
      unit: d.unit.trim(),
      difficulty: d.difficulty,
      skill: d.skill.trim(),
      explanation: d.explanation.trim(),
      score: d.score,
      options: d.options.map((o) => ({ text: o.text.trim(), correct: o.correct })),
    };
    if (!body.body) return this.formError.set('اكتب نص السؤال.');
    if (body.options.some((o) => !o.text)) return this.formError.set('املأ كل الاختيارات أو احذف الفارغ.');
    this.saving.set(true);
    this.formError.set(null);
    const call: Observable<unknown> = d.id === null ? this.api.create(body) : this.api.update(d.id, body);
    call.subscribe({
      next: () => {
        this.saving.set(false);
        this.draft.set(null);
        this.notice.set(d.id === null ? 'تمت إضافة السؤال.' : 'تم حفظ التعديل.');
        this.reload();
      },
      error: (e: unknown) => {
        this.saving.set(false);
        this.formError.set(this.messageFor(e));
      },
    });
  }

  protected remove(q: QuestionView): void {
    this.api.remove(q.id).subscribe({
      next: () => {
        this.notice.set('تم حذف السؤال.');
        this.reload();
      },
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  protected copy(q: QuestionView): void {
    this.api.copy(q.id).subscribe({
      next: () => {
        this.notice.set('تم نسخ السؤال، ويمكنك تعديل النسخة.');
        this.reload();
      },
      error: (e: unknown) => this.error.set(this.messageFor(e)),
    });
  }

  private reload(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.list({ unit: this.filter.unit, difficulty: this.filter.difficulty, q: this.filter.q }).subscribe({
      next: (list) => {
        this.questions.set(list);
        this.loading.set(false);
      },
      error: (e: unknown) => {
        this.loading.set(false);
        this.error.set(this.messageFor(e));
      },
    });
    this.api.units().subscribe({ next: (u) => this.units.set(u), error: () => undefined });
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 409) return 'السؤال مستخدم في اختبار: لا يُعدَّل ولا يُحذف. انسخه وعدّل النسخة.';
      if (err.status === 404) return 'السؤال غير موجود.';
      if (err.status === 400) return 'تحقق من البيانات (اختيار صحيح واحد فقط، واختيارات غير مكررة).';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
