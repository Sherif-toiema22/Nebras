import { fromLocalInput, toLocalInput } from './exam.model';

describe('exam time helpers', () => {
  it('round-trips a local datetime without shifting the hour', () => {
    const local = '2026-12-08T14:30';
    const iso = fromLocalInput(local);
    expect(toLocalInput(iso)).toBe(local);
  });

  it('stores the instant in ISO form with a timezone', () => {
    expect(fromLocalInput('2026-12-08T14:30')).toMatch(/Z$/);
  });
});
