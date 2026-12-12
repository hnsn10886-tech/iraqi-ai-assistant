# المساعد العراقي AI v1.0

تطبيق Android أصلي بواجهة محادثة داكنة. يتصل بمحرك محلي متوافق مع OpenAI Chat Completions API يعمل على نفس الهاتف عبر Termux.

## المتطلبات
- Android 8.0 أو أحدث.
- Termux.
- نموذج GGUF صغير (ينصح بالبدء بنموذج 1.5B أو 2B بضغط Q4 بسبب RAM الفعلية 8GB).

## بناء APK
يعمل GitHub Actions تلقائياً عند رفع الملفات إلى فرع `main`، أو يمكن تشغيله يدوياً من تبويب Actions عبر `Build Iraqi AI APK`.
بعد نجاح البناء، افتح نتيجة التشغيل ونزّل Artifact باسم `Iraqi-AI-v1.0`.

## تشغيل محرك النموذج من Termux
الأوامر الدقيقة تعتمد على طريقة تثبيت llama.cpp ومكان ملف النموذج. بعد تثبيت `llama.cpp` ووضع ملف GGUF، شغّل خادم llama-server على:
`127.0.0.1:8080`
مع تفعيل مسار `/v1/chat/completions`.

مثال عام (عدّل مسار النموذج حسب مكانه):
```bash
llama-server -m /path/to/model.gguf --host 127.0.0.1 --port 8080 -c 2048
