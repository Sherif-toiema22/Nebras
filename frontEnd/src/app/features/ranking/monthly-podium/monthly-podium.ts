import { HttpErrorResponse } from '@angular/common/http';
import { Component, effect, inject, input, signal } from '@angular/core';
import { currentMonth } from '../../ratings/rating.model';
import { MEDALS, StudentTop } from '../ranking.model';
import { RankingService } from '../ranking.service';

/** أول 3 في فصل الطالب وترتيبه هو فقط (لا يرى الطالب ترتيب زملائه الباقين). */
@Component({
  selector: 'app-monthly-podium',
  styleUrl: './monthly-podium.scss',
  templateUrl: './monthly-podium.html',
})
export class MonthlyPodium {
  private readonly api = inject(RankingService);

  readonly studentId = input.required<number>();

  protected readonly medals = MEDALS;
  protected readonly month = signal(currentMonth());
  protected readonly data = signal<StudentTop | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  constructor() {
    effect(() => {
      const id = this.studentId();
      const month = this.month();
      this.load(id, month);
    });
  }

  protected setMonth(value: string): void {
    if (value) this.month.set(value);
  }

  private load(id: number, month: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.studentTop(id, month).subscribe({
      next: (d) => {
        this.data.set(d);
        this.loading.set(false);
      },
      error: (e: unknown) => {
        this.data.set(null);
        this.loading.set(false);
        this.error.set(
          e instanceof HttpErrorResponse && e.status === 404
            ? 'هذا الطالب غير مسجّل في فصل بعد.'
            : 'تعذّر تحميل أوائل الشهر.',
        );
      },
    });
  }
}
