import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/auth/auth.guard';

const soon = () => import('./features/placeholder/coming-soon').then((m) => m.ComingSoon);

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/pages/login/login').then((m) => m.Login),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell/shell').then((m) => m.Shell),
    children: [
      {
        path: 'dashboard',
        data: { title: 'لوحة التحكم', subtitle: 'مرحباً بك في نبراس' },
        loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
      },
      {
        path: 'students',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'], title: 'الطلاب', subtitle: 'إدارة الطلاب المسجلين', role: 'STUDENT', singular: 'طالب', plural: 'الطلاب' },
        loadComponent: () => import('./features/users/pages/user-list/user-list').then((m) => m.UserList),
      },
      {
        path: 'teachers',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'], title: 'المدرسون', subtitle: 'إدارة المدرسين', role: 'TEACHER', singular: 'مدرس', plural: 'المدرسون' },
        loadComponent: () => import('./features/users/pages/user-list/user-list').then((m) => m.UserList),
      },
      {
        path: 'groups',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER'], title: 'المجموعات والحصص', subtitle: 'الفصول وطلابها' },
        loadComponent: () =>
          import('./features/classrooms/pages/classroom-list/classroom-list').then((m) => m.ClassroomList),
      },
      {
        path: 'attendance',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER'], title: 'الحضور', subtitle: 'تسجيل حضور وغياب الطلاب' },
        loadComponent: () =>
          import('./features/attendance/pages/attendance-sheet/attendance-sheet').then((m) => m.AttendanceSheet),
      },
      {
        path: 'accounts',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'], title: 'الحسابات', subtitle: 'قريبًا' },
        loadComponent: soon,
      },
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
    ],
  },
  { path: '**', redirectTo: 'dashboard' },
];
