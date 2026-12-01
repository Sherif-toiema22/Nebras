import { AttendanceStatus } from '../classrooms/classroom.model';

export interface Child {
  id: number;
  fullName: string;
  classroomId: number | null;
  classroomName: string | null;
}

export interface AttendanceItem {
  day: string;
  status: AttendanceStatus;
  note: string | null;
}

export interface StudentAttendance {
  records: AttendanceItem[];
  total: number;
  attendancePercent: number;
}

export interface AppNotification {
  id: number;
  body: string;
  read: boolean;
  createdAt: string;
}
