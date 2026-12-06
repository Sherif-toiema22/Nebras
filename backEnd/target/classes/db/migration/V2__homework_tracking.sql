-- المرحلة أ من الواجبات: تتبع الحالة والتقييم بدون رفع ملفات.
-- (رفع الصور لاحقًا يستخدم file_path الموجود.)

ALTER TABLE homework
  ADD COLUMN created_by BIGINT REFERENCES users(id),
  ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE INDEX idx_homework_classroom_due ON homework (classroom_id, due_at DESC);

ALTER TABLE homework_submissions ALTER COLUMN file_path DROP NOT NULL;

ALTER TABLE homework_submissions
  ADD COLUMN status    VARCHAR(10) NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN ('SUBMITTED','LATE','REDO')),
  ADD COLUMN grade     VARCHAR(12) CHECK (grade IN ('EXCELLENT','GOOD','NEEDS_WORK')),
  ADD COLUMN feedback  VARCHAR(300),
  ADD COLUMN graded_at TIMESTAMPTZ;

-- تذكير ولي الأمر مرة واحدة لكل طالب في كل واجب
CREATE TABLE homework_reminders (
  homework_id BIGINT NOT NULL REFERENCES homework(id) ON DELETE CASCADE,
  student_id  BIGINT NOT NULL REFERENCES students(user_id),
  sent_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (homework_id, student_id)
);
