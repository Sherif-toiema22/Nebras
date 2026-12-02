# دليل التشغيل

## تشغيل محلي
```bash
cd backend
docker compose up -d
```
ثم ضع الأسرار في **نفس نافذة الطرفية** (ويندوز PowerShell):
```powershell
$env:JWT_SECRET = "نص-عشوائي-طويل-لا-يقل-عن-32-حرفًا"
$env:ADMIN_PASSWORD = "كلمة-قوية-8-أحرف-على-الأقل"
mvn spring-boot:run
```
ماك/لينكس:
```bash
export JWT_SECRET="$(openssl rand -base64 48)"
export ADMIN_PASSWORD="كلمة-قوية"
mvn spring-boot:run
```
**النجاح:** يظهر سطر `تم إنشاء حساب المدير` وسطر `Started NebrasApplication`.

## مشاكل شائعة على ويندوز
| العَرَض | الحل |
|---|---|
| `docker compose up` يفشل بخطأ 500 عند تنزيل الصورة | مشكلة شبكة أو DNS في Docker. جرّب `postgres:16-alpine` أو غيّر الـ DNS أو أعد تشغيل Docker Desktop |
| `export` غير معروف | أنت في PowerShell. استخدم `$env:JWT_SECRET = "..."` |
| `JAVA_HOME is not defined` | اضبط `JAVA_HOME` على مجلد JDK، أو شغّل من IntelliJ |
| `Could not resolve placeholder 'JWT_SECRET'` | المتغير غير مضبوط في **نفس** النافذة. في IntelliJ ضعه في Run Configuration ▸ Environment variables |
| أخطاء `cannot find symbol` لدوال get/set | كان سببها Lombok، وقد أُزيل |
| دخول المدير يفشل بعد تغيير `ADMIN_PASSWORD` | المدير يُنشأ مرة واحدة. للبدء من جديد: `docker compose down -v` (يمسح كل البيانات) |

## سيناريو التحقق الأساسي
راجع قسم "تجربة سريعة" في `backend/README.md`. النتيجة المطلوبة:
1. المعلم يسجل غياب طالب.
2. ولي الأمر يدخل ويرى إشعارًا.
3. معلم آخر يطلب بيانات الطالب فيحصل على **403**.

## المتغيرات
| المتغير | الوصف |
|---|---|
| `JWT_SECRET` | سر توقيع التوكن (إجباري، 32 بايت فأكثر) |
| `ADMIN_PASSWORD` | كلمة سر المدير الأول |
| `ADMIN_EMAIL` | بريد المدير (افتراضي `admin@nebras.local`) |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | اتصال القاعدة |
| `CORS_ORIGIN` | عنوان الواجهة المسموح |

## نسخ احتياطي واسترجاع
```bash
docker compose exec -T db pg_dump -U nebras nebras | gzip > backup-$(date +%F).sql.gz
```
**لا نعتبر النسخة موثوقة حتى تُجرَّب استعادتها على جهاز آخر.**

## تشغيل الاختبارات
```bash
# مرة واحدة: قاعدة منفصلة للاختبارات
docker compose exec db psql -U nebras -c "CREATE DATABASE nebras_test;"
./mvnw test        # أو من IntelliJ: كليك يمين على src/test ثم Run Tests
```
الاختبارات تضبط الأسرار بنفسها. لتغيير القاعدة: `TEST_DB_URL` و`TEST_DB_USER` و`TEST_DB_PASSWORD`.

## قبل الإطلاق (قائمة تحقق)
- [ ] HTTPS مفعّل، وقاعدة البيانات غير مكشوفة للإنترنت
- [x] حد لمحاولات الدخول الفاشلة (ويحتاج ضبط عنوان العميل خلف Nginx)
- [ ] كلمة سر المدير الافتراضية غُيّرت
- [ ] نسخة احتياطية جُرّبت استعادتها
- [ ] موافقة أولياء الأمور على تسجيل بيانات أبنائهم
