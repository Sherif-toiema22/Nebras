import { Component, input, output } from '@angular/core';

/** نجوم من 1 إلى 5. للعرض فقط لو readonly. */
@Component({
  selector: 'app-star-rating',
  styleUrl: './star-rating.scss',
  template: `
    <span class="stars" role="group" [attr.aria-label]="label()">
      @for (n of stars; track n) {
        <button
          type="button"
          class="star"
          [class.on]="n <= (value() ?? 0)"
          [disabled]="readonly()"
          [attr.aria-label]="label() + ' ' + n"
          [attr.aria-pressed]="n === value()"
          (click)="picked.emit(n)"
        >
          ★
        </button>
      }
    </span>
  `,
})
export class StarRating {
  protected readonly stars = [1, 2, 3, 4, 5];

  readonly value = input<number | null>(null);
  readonly label = input('');
  readonly readonly = input(false);
  readonly picked = output<number>();
}
