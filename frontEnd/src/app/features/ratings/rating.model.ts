export type Criterion = 'commitment' | 'participation' | 'homework' | 'behavior';

export const CRITERIA: { key: Criterion; label: string }[] = [
  { key: 'commitment', label: 'الالتزام' },
  { key: 'participation', label: 'المشاركة' },
  { key: 'homework', label: 'الواجب' },
  { key: 'behavior', label: 'السلوك' },
];

/** سطر في كشف تقييم الفصل (القيم فارغة لمن لم يُقيَّم) */
export interface RatingRow {
  studentId: number;
  fullName: string;
  commitment: number | null;
  participation: number | null;
  homework: number | null;
  behavior: number | null;
  note: string | null;
}

export interface RatingHistoryItem {
  month: string;
  commitment: number;
  participation: number;
  homework: number;
  behavior: number;
  average: number;
  note: string | null;
}

export interface SaveRatingsRequest {
  classroomId: number;
  month: string;
  entries: {
    studentId: number;
    commitment: number;
    participation: number;
    homework: number;
    behavior: number;
    note?: string;
  }[];
}

/** الشهر الحالي بصيغة YYYY-MM بالتوقيت المحلي */
export function currentMonth(now: Date = new Date()): string {
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
}

export function isComplete(row: RatingRow): boolean {
  return CRITERIA.every((c) => row[c.key] !== null);
}
