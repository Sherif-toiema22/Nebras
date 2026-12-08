import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/auth/auth.guard';
import { AuthService } from './core/auth/auth.service';
import { homeFor } from './core/auth/session';

const home = () => homeFor(inject(AuthService).session()?.role);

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
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER', 'STUDENT'], title: 'لوحة التحكم', subtitle: 'مرحباً بك في نبراس' },
        loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
      },
      {
        path: 'family',
        canActivate: [roleGuard],
        data: { roles: ['PARENT'], title: 'متابعة أبنائي', subtitle: 'الحضور والإشعارات' },
        loadComponent: () => import('./features/family/pages/family-home/family-home').then((m) => m.FamilyHome),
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
        path: 'parents',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'], title: 'أولياء الأمور', subtitle: 'إدارة أولياء الأمور وربطهم بأبنائهم', role: 'PARENT', singular: 'ولي أمر', plural: 'أولياء الأمور' },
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
        path: 'ratings',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER'], title: 'التقييم', subtitle: 'تقييم الطلاب شهريًا' },
        loadComponent: () => import('./features/ratings/pages/rating-sheet/rating-sheet').then((m) => m.RatingSheet),
      },
      {
        path: 'top',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER'], title: 'أوائل الشهر', subtitle: 'ترتيب الطلاب بحسب التقييم' },
        loadComponent: () => import('./features/ranking/pages/top-sheet/top-sheet').then((m) => m.TopSheet),
      },
      {
        path: 'homework',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER'], title: 'الواجبات', subtitle: 'نشر الواجبات ومتابعة التسليم' },
        loadComponent: () => import('./features/homework/pages/homework-board/homework-board').then((m) => m.HomeworkBoard),
      },
      {
        path: 'my-homework',
        canActivate: [roleGuard],
        data: { roles: ['STUDENT'], title: 'واجباتي', subtitle: 'المطلوب وموعده وتقييمه' },
        loadComponent: () => import('./features/homework/pages/my-homework/my-homework').then((m) => m.MyHomework),
      },
      {
        path: 'questions',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER'], title: 'بنك الأسئلة', subtitle: 'أسئلتك الخاصة فقط' },
        loadComponent: () => import('./features/questions/pages/question-bank/question-bank').then((m) => m.QuestionBank),
      },
      {
        path: 'exams',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER'], title: 'الامتحانات', subtitle: 'امتحانات دورية من بنكك' },
        loadComponent: () => import('./features/exams/pages/exam-board/exam-board').then((m) => m.ExamBoard),
      },
      {
        path: 'my-exams',
        canActivate: [roleGuard],
        data: { roles: ['STUDENT'], title: 'امتحاناتي', subtitle: 'الامتحانات المفتوحة ونتائجك' },
        loadComponent: () => import('./features/exams/pages/my-exams/my-exams').then((m) => m.MyExams),
      },
      {
        path: 'subscriptions',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'TEACHER'], title: 'الاشتراكات', subtitle: 'متابعة من دفع اشتراك الشهر' },
        loadComponent: () =>
          import('./features/subscriptions/pages/subscription-sheet/subscription-sheet').then((m) => m.SubscriptionSheet),
      },
      { path: '', pathMatch: 'full', redirectTo: home },
    ],
  },
  { path: '**', redirectTo: home },
];
