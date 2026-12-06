import { Component, inject } from '@angular/core';
import { AuthService } from '../../../../core/auth/auth.service';
import { StudentHomeworkList } from '../../student-homework/student-homework';

/** صفحة "واجباتي" للطالب */
@Component({
  imports: [StudentHomeworkList],
  selector: 'app-my-homework',
  template: `
    @if (studentId; as id) {
      <app-student-homework [studentId]="id" />
    } @else {
      <p>تعذّر تحديد حسابك. سجّل الدخول من جديد.</p>
    }
  `,
})
export class MyHomework {
  protected readonly studentId = inject(AuthService).userId();
}
