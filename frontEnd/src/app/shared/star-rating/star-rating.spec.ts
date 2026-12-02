import { TestBed } from '@angular/core/testing';
import { StarRating } from './star-rating';

describe('StarRating', () => {
  it('fills the stars up to the value and emits the picked star', () => {
    const fixture = TestBed.createComponent(StarRating);
    fixture.componentRef.setInput('value', 3);
    fixture.componentRef.setInput('label', 'الالتزام');
    const picked: number[] = [];
    fixture.componentInstance.picked.subscribe((n: number) => picked.push(n));
    fixture.detectChanges();

    const stars = Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('.star')) as HTMLButtonElement[];
    expect(stars.filter((s) => s.classList.contains('on'))).toHaveLength(3);

    stars[4].click();
    expect(picked).toEqual([5]);
  });

  it('cannot be changed when readonly', () => {
    const fixture = TestBed.createComponent(StarRating);
    fixture.componentRef.setInput('readonly', true);
    fixture.detectChanges();

    const first = (fixture.nativeElement as HTMLElement).querySelector('.star') as HTMLButtonElement;
    expect(first.disabled).toBe(true);
  });
});
