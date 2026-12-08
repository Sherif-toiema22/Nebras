-- بنك الأسئلة صار مِلكًا لمدرس (تعدد المدرسين، ADR-0004).
-- كل سؤال له مالك، ولا يراه ولا يعدّله مدرس آخر.

ALTER TABLE questions ADD COLUMN owner_id BIGINT REFERENCES users(id);

-- أي أسئلة سابقة (لا توجد عمليًا) تُنسب لأول مدير حتى لا تفشل القيود
UPDATE questions
   SET owner_id = (SELECT id FROM users WHERE role = 'ADMIN' ORDER BY id LIMIT 1)
 WHERE owner_id IS NULL;

ALTER TABLE questions ALTER COLUMN owner_id SET NOT NULL;

ALTER TABLE questions
  ADD COLUMN created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  ADD COLUMN explanation VARCHAR(500);   -- شرح الإجابة، يظهر بعد انتهاء الاختبار

CREATE INDEX idx_questions_owner ON questions (owner_id, unit);
