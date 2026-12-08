export interface TeacherExamRow {
  id: number;
  title: string;
  opensAt: string;
  closesAt: string;
  durationMinutes: number;
  status: 'UPCOMING' | 'OPEN' | 'CLOSED';
  questionCount: number;
  attemptCount: number;
  submittedCount: number;
}

export interface ExamDetail {
  id: number;
  title: string;
  opensAt: string;
  closesAt: string;
  durationMinutes: number;
  questionIds: number[];
  hasAttempts: boolean;
}

export interface ExamRequest {
  title: string;
  opensAt: string;
  closesAt: string;
  durationMinutes: number;
  questionIds: number[];
}

export interface StudentExamRow {
  id: number;
  title: string;
  opensAt: string;
  closesAt: string;
  durationMinutes: number;
  status: 'UPCOMING' | 'OPEN' | 'CLOSED';
  myState: 'NOT_STARTED' | 'IN_PROGRESS' | 'SUBMITTED';
  myScore: number | null;
  maxScore: number;
}

export interface OptionForStudent {
  id: number;
  text: string;
}

export interface QuestionForStudent {
  id: number;
  position: number;
  body: string;
  maxScore: number;
  options: OptionForStudent[];
}

export interface StartView {
  attemptId: number;
  title: string;
  deadline: string | null;
  submitted: boolean;
  questions: QuestionForStudent[];
  answers: { questionId: number; optionId: number | null }[];
}

export interface QuestionResult {
  questionId: number;
  position: number;
  body: string;
  maxScore: number;
  score: number;
  chosenOptionId: number | null;
  chosenText: string | null;
  correct: boolean | null;
  correctText: string | null;
  explanation: string | null;
}

export interface MyResult {
  examId: number;
  title: string;
  closed: boolean;
  score: number;
  maxScore: number;
  questions: QuestionResult[];
}

export interface Results {
  examId: number;
  title: string;
  status: string;
  students: { studentId: number; fullName: string; state: string; score: number | null }[];
  questions: { questionId: number; position: number; body: string; answered: number; correct: number; correctPercent: number }[];
}

/** تحويل ISO إلى قيمة حقل datetime-local بالتوقيت المحلي */
export function toLocalInput(iso: string): string {
  const d = new Date(iso);
  const p = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}`;
}

/** قيمة datetime-local إلى ISO (يحفظ المنطقة الزمنية) */
export function fromLocalInput(local: string): string {
  return new Date(local).toISOString();
}

export function formatWhen(iso: string): string {
  return new Date(iso).toLocaleString('ar-EG', { weekday: 'short', day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' });
}

export const STATUS_AR: Record<string, string> = { UPCOMING: 'قادم', OPEN: 'مفتوح الآن', CLOSED: 'مقفول' };
