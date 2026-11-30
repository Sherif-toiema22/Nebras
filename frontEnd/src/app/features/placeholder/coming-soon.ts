import { Component, input } from '@angular/core';

/** صفحة مؤقتة للأقسام التي لم تُبنَ بعد، حتى لا تكون الروابط ميتة. */
@Component({
  selector: 'app-coming-soon',
  template: `
    <section class="box">
      <div class="icon" aria-hidden="true">◌</div>
      <h2>{{ title() }}</h2>
      <p>هذا القسم قيد التجهيز وسيُضاف في إحدى المراحل القادمة.</p>
    </section>
  `,
  styles: `
    .box {
      background: white;
      border: 1px dashed #cfd6e1;
      border-radius: 13px;
      padding: 60px 20px;
      text-align: center;
      color: var(--muted);
    }
    .icon {
      font-size: 34px;
      color: var(--gold);
    }
    h2 {
      color: var(--navy);
      margin: 10px 0 6px;
    }
    p {
      margin: 0;
    }
  `,
})
export class ComingSoon {
  readonly title = input('هذا القسم');
}
