import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { ClassroomSummary } from '../../../classrooms/classroom.model';
import { ClassroomsService } from '../../../classrooms/classrooms.service';
import { currentMonth } from '../../../ratings/rating.model';
import { ClassroomTop, MEDALS } from '../../ranking.model';
import { RankingService } from '../../ranking.service';

@Component({
  selector: 'app-top-sheet',
  styleUrl: './top-sheet.scss',
  templateUrl: './top-sheet.html',
})
export class TopSheet {
  private readonly classroomsApi = inject(ClassroomsService);
  private readonly api = inject(RankingService);

  protected readonly medals = MEDALS;

  protected readonly classrooms = signal<ClassroomSummary[]>([]);
  protected readonly classroomId = signal<number | null>(null);
  protected readonly month = signal(currentMonth());
  protected readonly top = signal<ClassroomTop | null>(null);

  protected readonly loadingClassrooms = signal(true);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  /** أول 3 مراكز (قد تزيد عن 3 أشخاص عند التعادل التام) */
  protected readonly podium = computed(() => this.top()?.ranked.filter((r) => r.rank <= 3) ?? []);

  constructor() {
    this.classroomsApi.list().subscribe({
      next: (list) => {
        this.classrooms.set(list);
        this.loadingClassrooms.set(false);
        if (list.length === 1) this.selectClassroom(list[0].id);
      },
      error: (e: unknown) => {
        this.loadingClassrooms.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  protected selectClassroom(id: number | null): void {
    this.classroomId.set(id);
    this.load();
  }

  protected setMonth(value: string): void {
    if (!value) return;
    this.month.set(value);
    this.load();
  }

  protected unratedNames(t: ClassroomTop): string {
    return t.unrated.map((u) => u.fullName).join('، ');
  }

  private load(): void {
    const id = this.classroomId();
    this.top.set(null);
    this.error.set(null);
    if (id === null) return;
    this.loading.set(true);
    this.api.classroomTop(id, this.month()).subscribe({
      next: (t) => {
        this.top.set(t);
        this.loading.set(false);
      },
      error: (e: unknown) => {
        this.loading.set(false);
        this.error.set(this.messageFor(e));
      },
    });
  }

  private messageFor(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 403) return 'ليست لديك صلاحية على هذا الفصل.';
      if (err.status === 400) return 'تحقق من الشهر المختار.';
      if (err.status === 0 || err.status >= 500) return 'تعذّر الاتصال بالخادم. تأكد أن الخلفية تعمل.';
    }
    return 'حدث خطأ غير متوقع. حاول مرة أخرى.';
  }
}
