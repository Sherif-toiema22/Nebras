import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { QuestionBank } from './question-bank';

describe('QuestionBank', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(QuestionBank);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne((r) => r.url === '/api/questions').flush([
      { id: 1, body: 'ما ناتج 2+2؟', unit: 'الحساب', difficulty: 1, skill: null, explanation: null, score: 1, used: false,
        options: [{ id: 10, text: '4', correct: true }, { id: 11, text: '5', correct: false }] },
    ]);
    http.expectOne('/api/questions/units').flush(['الحساب']);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const button = (text: string) =>
      Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === text) as HTMLButtonElement;
    return { fixture, http, el, button };
  }

  it('shows the questions returned for this teacher', () => {
    const { el, http } = setup();
    expect(el.textContent).toContain('ما ناتج 2+2؟');
    expect(el.querySelector('.list')?.querySelectorAll('li')).toHaveLength(1);
    http.verify();
  });

  it('does not send a question with an empty option', () => {
    const { fixture, http, el, button } = setup();
    button('سؤال جديد').click();
    fixture.detectChanges();
    const body = el.querySelector('textarea[name="body"]') as HTMLTextAreaElement;
    body.value = 'س';
    body.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    (el.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    http.expectNone('/api/questions');
    expect(el.querySelector('.alert')?.textContent).toContain('املأ كل الاختيارات');
    http.verify();
  });

  it('explains that a used question cannot be deleted (409)', () => {
    const { fixture, http, el, button } = setup();
    button('حذف').click();
    http.expectOne('/api/questions/1').flush('x', { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();
    expect(el.querySelector('.alert')?.textContent).toContain('مستخدم في اختبار');
    http.verify();
  });
});
