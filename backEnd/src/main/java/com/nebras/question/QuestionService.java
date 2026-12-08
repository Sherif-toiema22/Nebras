package com.nebras.question;

import com.nebras.question.QuestionDtos.*;
import com.nebras.security.AuthUser;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * بنك أسئلة كل مدرس معزول عن غيره. المدرس لا يرى إلا أسئلته، وأي معرّف لسؤال غيره = 404
 * (لا نكشف حتى وجوده). المدير (مدير المنصة) يصل لأي سؤال للدعم، لكن قائمته تعرض أسئلته هو فقط.
 */
@Service
public class QuestionService {
    private final QuestionRepository questions;
    private final QuestionOptionRepository options;

    public QuestionService(QuestionRepository questions, QuestionOptionRepository options) {
        this.questions = questions; this.options = options;
    }

    private Question owned(AuthUser u, long id) {
        Question q = questions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "السؤال غير موجود"));
        if (!q.getOwnerId().equals(u.id()) && !u.role().equals("ADMIN"))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "السؤال غير موجود");
        return q;
    }

    private static void validateOptions(List<OptionInput> list) {
        if (list.stream().filter(OptionInput::correct).count() != 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "يجب أن يكون هناك اختيار صحيح واحد بالضبط");
        Set<String> seen = new HashSet<>();
        for (OptionInput o : list)
            if (!seen.add(o.text().trim().toLowerCase(Locale.ROOT)))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "الاختيارات يجب ألا تتكرر");
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private void fill(Question q, QuestionRequest r) {
        q.setBody(r.body().trim());
        q.setUnit(clean(r.unit()));
        q.setDifficulty(r.difficulty());
        q.setSkill(clean(r.skill()));
        q.setExplanation(clean(r.explanation()));
        q.setMaxScore(r.score() == null ? BigDecimal.ONE : r.score());
    }

    private void saveOptions(long questionId, List<OptionInput> list) {
        for (OptionInput o : list) {
            QuestionOption opt = new QuestionOption();
            opt.setQuestionId(questionId);
            opt.setText(o.text().trim());
            opt.setCorrect(o.correct());
            options.save(opt);
        }
    }

    private List<QuestionView> views(List<Question> list) {
        if (list.isEmpty()) return List.of();
        List<Long> ids = list.stream().map(Question::getId).toList();
        Set<Long> used = new HashSet<>(questions.usedAmong(ids));
        Map<Long, List<QuestionOption>> byQuestion = options.findByQuestionIdInOrderByIdAsc(ids).stream()
                .collect(Collectors.groupingBy(QuestionOption::getQuestionId));
        return list.stream().map(q -> new QuestionView(q.getId(), q.getBody(), q.getUnit(), q.getDifficulty(), q.getSkill(),
                q.getExplanation(), q.getMaxScore(), used.contains(q.getId()),
                byQuestion.getOrDefault(q.getId(), List.of()).stream()
                        .map(o -> new OptionView(o.getId(), o.getText(), o.isCorrect())).toList())).toList();
    }

    @Transactional(readOnly = true)
    public List<QuestionView> list(AuthUser u, String unit, Integer difficulty, String text) {
        String needle = text == null || text.isBlank() ? null : text.trim().toLowerCase(Locale.ROOT);
        List<Question> mine = questions.findByOwnerIdOrderByCreatedAtDesc(u.id()).stream()
                .filter(q -> unit == null || unit.isBlank() || unit.trim().equalsIgnoreCase(q.getUnit()))
                .filter(q -> difficulty == null || difficulty.equals(q.getDifficulty()))
                .filter(q -> needle == null || q.getBody().toLowerCase(Locale.ROOT).contains(needle))
                .toList();
        return views(mine);
    }

    @Transactional(readOnly = true)
    public List<String> units(AuthUser u) {
        return questions.findByOwnerIdOrderByCreatedAtDesc(u.id()).stream().map(Question::getUnit)
                .filter(x -> x != null).distinct().sorted().toList();
    }

    @Transactional(readOnly = true)
    public QuestionView get(AuthUser u, long id) {
        return views(List.of(owned(u, id))).get(0);
    }

    @Transactional
    public Long create(AuthUser u, QuestionRequest r) {
        validateOptions(r.options());
        Question q = new Question();
        q.setOwnerId(u.id());
        q.setType(QuestionType.MCQ);
        q.setSource("MANUAL");
        q.setApproved(true);
        fill(q, r);
        Long id = questions.save(q).getId();
        saveOptions(id, r.options());
        return id;
    }

    /** لا يُعدَّل سؤال مستخدم في اختبار (حتى لا تتغير نتائج مصحَّحة). يُنسخ ويُعدَّل النسخة. */
    @Transactional
    public void update(AuthUser u, long id, QuestionRequest r) {
        Question q = owned(u, id);
        if (!questions.usedAmong(List.of(id)).isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "السؤال مستخدم في اختبار. انسخه وعدّل النسخة.");
        validateOptions(r.options());
        fill(q, r);
        questions.save(q);
        options.deleteByQuestionId(id);
        options.flush();
        saveOptions(id, r.options());
    }

    @Transactional
    public void delete(AuthUser u, long id) {
        Question q = owned(u, id);
        if (!questions.usedAmong(List.of(id)).isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "السؤال مستخدم في اختبار ولا يمكن حذفه.");
        options.deleteByQuestionId(id);
        options.flush();
        questions.delete(q);
    }

    /** نسخة جديدة مملوكة لمن نسخها (لتعديل سؤال مستخدم، أو لتكرار صياغة). */
    @Transactional
    public Long copy(AuthUser u, long id) {
        Question src = owned(u, id);
        Question q = new Question();
        q.setOwnerId(u.id());
        q.setType(QuestionType.MCQ);
        q.setSource("MANUAL");
        q.setApproved(true);
        q.setBody(src.getBody());
        q.setUnit(src.getUnit());
        q.setDifficulty(src.getDifficulty());
        q.setSkill(src.getSkill());
        q.setExplanation(src.getExplanation());
        q.setMaxScore(src.getMaxScore());
        Long newId = questions.save(q).getId();
        for (QuestionOption o : options.findByQuestionIdOrderByIdAsc(id)) {
            QuestionOption copy = new QuestionOption();
            copy.setQuestionId(newId);
            copy.setText(o.getText());
            copy.setCorrect(o.isCorrect());
            options.save(copy);
        }
        return newId;
    }
}
