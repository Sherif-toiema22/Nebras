export type HomeworkStatus = 'SUBMITTED' | 'LATE' | 'REDO';
export type HomeworkGrade = 'EXCELLENT' | 'GOOD' | 'NEEDS_WORK';

export const STATUS_LABELS: Record<HomeworkStatus, string> = {
  SUBMITTED: 'سلّم',
  LATE: 'سلّم متأخرًا',
  REDO: 'مطلوب إعادة',
};

export const GRADE_LABELS: Record<HomeworkGrade, string> = {
  EXCELLENT: 'ممتاز',
  GOOD: 'جيد',
  NEEDS_WORK: 'يحتاج تحسين',
};

export interface HomeworkItem {
  id: number;
  title: string;
  details: string | null;
  dueDate: string;
  overdue: boolean;
  submittedCount: number;
  totalStudents: number;
}

export interface HomeworkRow {
  studentId: number;
  fullName: string;
  status: HomeworkStatus | null;
  grade: HomeworkGrade | null;
  feedback: string | null;
  reminded: boolean;
}

export interface HomeworkDetail {
  id: number;
  classroomId: number;
  title: string;
  details: string | null;
  dueDate: string;
  overdue: boolean;
  rows: HomeworkRow[];
}

export interface HomeworkRequest {
  title: string;
  details: string;
  dueDate: string;
}

export interface StudentHomework {
  id: number;
  title: string;
  details: string | null;
  dueDate: string;
  overdue: boolean;
  status: HomeworkStatus | null;
  grade: HomeworkGrade | null;
  feedback: string | null;
}

export interface HomeworkSummaryRow {
  studentId: number;
  fullName: string;
  submitted: number;
  total: number;
  suggestedStars: number | null;
}

export interface SaveResult {
  saved: number;
  parentsNotified: number;
}

export interface RemindResult {
  sent: number;
  skipped: number;
}

/** يضيف أيامًا لتاريخ بصيغة YYYY-MM-DD دون التأثر بفرق التوقيت */
export function addDays(day: string, days: number): string {
  const [y, m, d] = day.split('-').map(Number);
  const date = new Date(y, m - 1, d + days);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

export function formatDue(day: string): string {
  return new Date(`${day}T00:00:00`).toLocaleDateString('ar-EG', { weekday: 'long', day: 'numeric', month: 'long' });
}
