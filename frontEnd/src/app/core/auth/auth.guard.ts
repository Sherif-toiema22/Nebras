import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** يمنع فتح الصفحات المحمية بدون تسجيل دخول. (تحسين للتجربة فقط، والحماية الحقيقية في الخادم.) */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isLoggedIn() ? true : router.createUrlTree(['/login']);
};

/** يسمح بالمسار لأدوار محددة فقط (data.roles). غيرهم يُحوَّلون للوحة التحكم. */
export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const roles: unknown = route.data['roles'];
  const role = auth.session()?.role;
  return Array.isArray(roles) && role !== undefined && roles.includes(role) ? true : router.createUrlTree(['/dashboard']);
};

/** من سجّل دخوله لا يحتاج صفحة الدخول. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isLoggedIn() ? router.createUrlTree(['/dashboard']) : true;
};
