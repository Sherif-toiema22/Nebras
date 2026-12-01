export type Role = 'STUDENT' | 'TEACHER' | 'PARENT' | 'ADMIN';

/** شكل الرد من POST /api/auth/login */
export interface LoginResponse {
  token: string;
  role: Role;
  name: string;
}

export type Session = LoginResponse;

export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'المدير',
  TEACHER: 'المعلم',
  PARENT: 'ولي الأمر',
  STUDENT: 'الطالب',
};

/** الصفحة الرئيسية لكل دور بعد الدخول */
export function homeFor(role: Role | undefined): string {
  return role === 'PARENT' ? '/family' : '/dashboard';
}

/** هل انتهت صلاحية التوكن؟ (نقرأ حقل exp من وسط الـ JWT دون التحقق من التوقيع، فهذا للراحة فقط والخادم هو الحَكَم) */
export function isTokenExpired(token: string, now: number = Date.now()): boolean {
  try {
    const payload = token.split('.')[1];
    if (!payload) return true;
    const json = atob(payload.replace(/-/g, '+').replace(/_/g, '/'));
    const exp = (JSON.parse(json) as { exp?: unknown }).exp;
    return typeof exp !== 'number' || exp * 1000 <= now;
  } catch {
    return true;
  }
}
