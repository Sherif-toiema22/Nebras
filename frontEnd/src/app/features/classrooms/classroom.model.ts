export type AttendanceStatus = 'PRESENT' | 'LATE' | 'ABSENT';

export interface ClassroomSummary {
  id: number;
  name: string;
  teacherId: number;
  teacherName: string;
  studentCount: number;
}

/** سطر في كشف حضور فصل (status فارغ = لم يُسجَّل بعد) */
export interface SheetRow {
  studentId: number;
  fullName: string;
  status: AttendanceStatus | null;
  note: string | null;
}

export interface SaveAttendanceRequest {
  classroomId: number;
  day: string;
  records: { studentId: number; status: AttendanceStatus }[];
}

export interface SaveAttendanceResult {
  saved: number;
  parentsNotified: number;
}

export const STATUS_LABELS: Record<AttendanceStatus, string> = {
  PRESENT: 'حاضر',
  LATE: 'متأخر',
  ABSENT: 'غائب',
};

/** تاريخ اليوم بالتوقيت المحلي بصيغة YYYY-MM-DD (لا نستخدم toISOString لأنه UTC ويزحزح اليوم) */
export function todayLocal(now: Date = new Date()): string {
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${m}-${d}`;
}
