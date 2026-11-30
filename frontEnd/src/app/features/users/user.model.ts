import { Role } from '../../core/auth/session';

/** شكل عنصر القائمة من GET /api/admin/users?role= (بدون كلمة السر أبدًا) */
export interface UserSummary {
  id: number;
  role: Role;
  fullName: string;
  email: string;
  phone: string | null;
  active: boolean;
}

export interface NewUser {
  role: Role;
  fullName: string;
  email: string;
  password: string;
  phone?: string;
}
