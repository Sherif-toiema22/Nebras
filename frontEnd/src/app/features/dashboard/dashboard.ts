import { Component, inject, signal } from '@angular/core';
import { AuthService } from '../../core/auth/auth.service';
import { ClassroomsService } from '../classrooms/classrooms.service';
import { UsersService } from '../users/users.service';

@Component({
  selector: 'app-dashboard',
  styleUrl: './dashboard.scss',
  templateUrl: './dashboard.html',
})
export class Dashboard {
  private readonly users = inject(UsersService);
  private readonly classroomsApi = inject(ClassroomsService);

  protected readonly students = signal<number | null>(null);
  protected readonly teachers = signal<number | null>(null);
  protected readonly groups = signal<number | null>(null);

  constructor() {
    const role = inject(AuthService).session()?.role;
    if (role === 'ADMIN' || role === 'TEACHER') {
      this.classroomsApi.list().subscribe({ next: (l) => this.groups.set(l.length), error: () => undefined });
    }
    // قوائم المستخدمين مسموحة للمدير فقط، فلا نطلبها لغيره
    if (role === 'ADMIN') {
      this.users.list('STUDENT').subscribe({ next: (l) => this.students.set(l.length), error: () => undefined });
      this.users.list('TEACHER').subscribe({ next: (l) => this.teachers.set(l.length), error: () => undefined });
    }
  }
}
