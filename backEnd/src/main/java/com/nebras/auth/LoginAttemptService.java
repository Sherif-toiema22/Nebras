package com.nebras.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * يحدّ محاولات الدخول الفاشلة: بعد {@value #MAX_FAILURES} محاولات فاشلة خلال 15 دقيقة
 * تُرفض كل المحاولات (حتى الصحيحة) حتى تنتهي المهلة المحسوبة من أول فشل.
 * المفتاح = البريد + عنوان العميل، حتى لا يستطيع مهاجم إيقاف حساب غيره من جهاز آخر.
 * الحالة في الذاكرة: تُمسح عند إعادة التشغيل، وتصلح لخادم واحد.
 */
@Component
public class LoginAttemptService {
    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private record Attempts(int count, Instant firstFailure) {}

    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public static String key(String email, String clientAddress) {
        return email.trim().toLowerCase() + "|" + clientAddress;
    }

    public boolean isBlocked(String key) {
        Attempts a = attempts.get(key);
        if (a == null) return false;
        if (expired(a)) {
            attempts.remove(key, a);
            return false;
        }
        return a.count() >= MAX_FAILURES;
    }

    public void recordFailure(String key) {
        Instant now = clock.instant();
        attempts.compute(key, (k, a) -> a == null || expired(a) ? new Attempts(1, now) : new Attempts(a.count() + 1, a.firstFailure()));
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    private boolean expired(Attempts a) {
        return !clock.instant().isBefore(a.firstFailure().plus(WINDOW));
    }
}
