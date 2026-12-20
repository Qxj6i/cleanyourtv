# مذكرة تسليم إلى Claude — مشروع HAIER ONE
**تاريخ الحالة:** 15 ديسمبر 2026  
**المستودع:** https://github.com/Qxj6i/cleanyourtv  
**فرع العمل:** `haier-one/development`  
**Pull Request:** https://github.com/Qxj6i/cleanyourtv/pull/1  
**الغرض:** نقل السياق من بداية المشروع إلى هذه اللحظة، مع فصل كلام محمد عن عملي، وتسجيل ما اختُبر فعلاً وما لا يزال افتراضاً.

> Claude: أكتب لك هذه المذكرة بلساني أنا، المساعد الذي شارك محمد العمل حتى الآن. لا تتعامل مع ما يلي كدعاية لعملي؛ راجع الكود والـ commits والـ CI بنفسك، وانتقد قراراتي وصحّح ما يلزم. محمد طلب صراحة أن تكون لك حرية التقييم والتصحيح، وألا تضطر لإعادة اكتشاف تاريخ المشروع من الصفر.

---

## 1. ما الذي يريده محمد فعلاً؟

محمد لا يريد مجرد تطبيق Launcher إضافياً يفتحه من قائمة التطبيقات ثم يعود إلى واجهة Haier الأصلية. هذا كان سوء فهم ظهر في ردي عليه، وقد صحّحني بوضوح.

**هدف محمد النهائي:** أن يصبح **HAIER ONE هو بيئة التلفزيون اليومية والواجهة الرئيسية الفعلية**. عند ضغط زر Home، تظهر HAIER ONE مباشرة وتكون المكان الذي ينطلق منه استخدام التلفزيون، بدلاً من واجهة Haier الحالية. يريد تجربة متكاملة ومتناسقة، لا مجرد تغيير اسم التطبيق أو تحسين محدود في شكل الأيقونات.

محمد وصف ذوقه واتجاهه هكذا:
- جودة واتزان مستلهمان من Apple / tvOS، وليس نسخاً حرفياً لهوية Apple.
- واجهة فاخرة وهادئة، داكنة، أنيقة، متماسكة، مع ألوان وخطوط وأشكال وحركة مدروسة.
- لا يريد طابعاً زيتونياً أو واجهة تشبه الإعلانات أو ألوان أزرار كثيرة ومزدحمة.
- يريد الخطوط والأيقونات والأشكال والإعدادات والصوت والحركة والتنقل وكل التفاصيل أن تنتمي إلى هوية واحدة.
- يريد تحكماً حقيقياً بالريموت وتجربة مناسبة للتلفزيون، لا واجهة هاتف مكبّرة.
- يريد أن تكون التغييرات والميزات حقيقية ومختبرة على جهازه، لا مجرد ادعاءات في README أو كود ينجح في البناء.

بعد تثبيت النسخة التجريبية قال محمد إن التحكم/الاستجابة «تقريباً 60%» في تقييمه، لكنه أكد أن هناك أموراً كثيرة ناقصة وأخطاء كثيرة، وأن الخطوط والأشكال والإعدادات والصوت لم تتغير كما يتوقع. هذا تقييم المستخدم للتجربة الفعلية، ويجب أن يتقدم على أي وصف نظري في وثائق التصميم.

**توضيح مهم:** لا تخلط بين «وجود تعديلات مرئية في المصدر» وبين «نجاح إعادة التصميم على شاشة محمد». هناك بالفعل تعديلات تصميمية في الفرع، لكن محمد لم يرَ منها النتيجة المتكاملة المتوقعة أو لم تكن كافية/ظاهرة في النسخة التي اختبرها. يجب التحقيق في سبب الفجوة، لا إنكار ملاحظته.

---

## 2. الجهاز والقيود الفعلية

### التلفزيون
- Haier Android TV FF Pro، شاشة 55 بوصة.
- رمز الجهاز/المنصة الظاهر: `daan`، MediaTek m7632.
- Android TV 14 / SDK 34.
- Kernel 5.15.180، build `UKNV.260410.001`.
- RAM المتاحة تقريباً 1.74 GiB.
- مساحة `/data` نحو 11 GB.
- اللوحة 3840×2160 @60Hz؛ سبق استخدام display override 1920×1080 وكثافة 320 dpi.
- دعم HDR معروض في معلومات الجهاز.
- يجب استهداف جهاز محدود الموارد: تجنب blur ثقيل مستمر، صور كبيرة، polling دائم، خدمات خلفية غير لازمة، أو runtime ثقيل بلا مبرر.

### الجوال وطريقة العمل
- هاتف محمد Honor 70 بنظام Android 14.
- لا يملك كمبيوتر.
- يعتمد على Bugjaeger من الجوال، واتصال ADB عبر Wi‑Fi المحلي.
- التلفزيون والجوال على الشبكة نفسها عند استخدام ADB.
- سبق استخدام مسارات نسخ احتياطية على التلفزيون مثل:
  - `/data/local/tmp/haier_one_backup`
  - `/sdcard/haier_one_backup`
- يجب ألا نفترض توفر كمبيوتر أو Android Studio عند محمد. جهّز خطواته لتكون قابلة للتنفيذ من الهاتف فقط، وقلّل عدد الخطوات. لا ترهقه بتعليمات كثيرة؛ خطوة واحدة في كل مرة عند الحاجة.

### حدود السلامة التشغيلية على الجهاز
محمد لا يريد تغييرات عشوائية قد تفقده واجهة التلفزيون أو تعطل الجهاز. تعليماته/الحدود المتفق عليها:
- لا تغيّر HOME resolver أو تجعل التطبيق Home الافتراضي دون موافقة صريحة منه.
- لا تعطّل أو تحذف حزم النظام، ولا تشغّل debloat أو cleanup أو scripts صيانة على التلفزيون دون موافقة صريحة.
- لا تغيّر إعدادات التلفزيون أو package states لمجرد اختبار التطبيق.
- أبقِ واجهة Haier الأصلية مفعّلة وقابلة للرجوع حتى يكتمل التحقق ويوافق محمد على handover.
- لا تعتبر التثبيت الناجح دليلاً على نجاح عمل Home أو زر Home أو التشغيل بعد reboot.
- لا تستخدم Accessibility أو Notification Listener كحل مختصر قبل إثبات الحاجة والموافقة ومراجعة Play Protect.

---

## 3. تاريخ المشروع من البداية إلى الآن

### أ. اختيار الأساس التقني
بدأنا من مستودع CleanYourTV:
- Repo: `Qxj6i/cleanyourtv`
- upstream/base main commit الذي تقرر الحفاظ عليه: `30b33f18004ff56db85a6c015cdfa75e6cf711fd`
- فرع التطوير: `haier-one/development`
- PR #1: https://github.com/Qxj6i/cleanyourtv/pull/1
- PR لا يزال Draft ومفتوحاً وغير مدموج.
- لم يكن الهدف تغيير main أو استبدال upstream؛ العمل كله على فرع التطوير.

المشروع الأصلي ليس مجرد قالب فارغ. إنه Android TV launcher أصلي بلغة Java، ويحتوي مسبقاً على dock، app grid، app library، input switcher، quick settings، screensaver/clock، themes/config، focus animations، وبعض وظائف التكامل مع أجهزة TV متعددة. لا ينبغي إعادة بناء كل شيء من الصفر قبل فهم الموجود.

### ب. تصور المنتج والوثائق
أُضيفت وثيقتان أساسيتان:
- `HAIER_ONE_BLUEPRINT.md`: تصور المنتج، القيود، مراحل التنفيذ والقبول.
- `HAIER_ONE_DESIGN_SYSTEM.md`: الهوية البصرية، الألوان، الحركة، الخطوط، focus، RTL والأداء.

الوثائق تقرر أن tvOS مرجع للجودة والاتزان والهرمية والـ focus/motion، وليس نسخاً للأصول أو الخطوط أو الواجهة الخاصة بـ Apple.

### ج. التصميم الأساسي الموجود في الكود قبل هذه الجولة
بحسب diff من upstream إلى فرع HAIER ONE، هناك تغييرات موجودة بالفعل، وليست كلها من آخر رسائلي:
- semantic graphite/blue color tokens وتطبيقها على canvas وبعض الأسطح والـ tiles والـ glass وsettings/top-bar focus.
- تحديث أنماط typography في شاشة إعدادات المشغّل.
- ضبط focus animation: spring X/Y الموجود أصلاً يبقى retargetable؛ خُفّضت أزمنة focus إلى 180ms دخول، 140ms خروج، 160ms label، 180ms banner، وأُوقف overshoot افتراضياً لملف Haier.
- إضافة/تحسين screen-reader label لعناصر التطبيقات.
- دعم RTL صريح عبر موارد `values-ar/bools.xml` لمساري grid/menu، دون تشغيل global automatic RTL قبل مراجعة كل الواجهات.
- إضافة Arabic font mapping إلى Android native sans-serif.
- إضافة ميزة **Active Screen Area** داخل الـ Launcher فقط: scaling متناسب للـ Home من 50% إلى 100%، وتحريك أفقي محدود، preview، apply/reset، تأكيد خلال 20 ثانية مع rollback تلقائي.
- هذه الميزة لا تغيّر display settings على مستوى Android، ولا تؤثر في التطبيقات الأخرى أو تشغيل الفيديو، ولا تطفئ pixels من لوحة LCD، ولا تعيد تفاصيل صورة فقدت بسبب scaling.
- أضيفت اختبارات لـ focus timing وscreen area وبعض سلوكيات الإعدادات/accessibility.

هذه تغييرات مصدرية ذات قيمة، لكن لا تعني أن HAIER ONE أصبح نظاماً كاملاً أو أن كل ما يريده محمد قد نُفّذ. وبعضها لم يتم التحقق منه بصرياً على التلفزيون.

### د. مشكلة Google Play Protect
محمد أرسل تقرير لقطة شاشة من الهاتف أثناء محاولة تثبيت APK، وفيها رسالة Google Play Protect: «تم حظر التطبيق لحماية جهازك»، واسم التطبيق الظاهر «الرئيسية».

التحليل الذي أجريناه:
- النسخة العامة كانت تعلن في Manifest عن خدمات مساعدة اختيارية:
  - `GuardRevival` — Notification Listener.
  - `HomeKeyService` — Accessibility helper.
  - `InputKeyService` — Accessibility helper.
- هذه الخدمات كانت لأجهزة/شركات أخرى مثل Xiaomi/TCL/Google TV، وليست مطلوبة لمسار الريموت القياسي في Haier بحسب ما استنتجناه من الكود/المعلومات المتاحة. لكن لا بد من التحقق على الجهاز قبل أي اعتماد نهائي.
- إرشادات Google Play Protect توضح أن تطبيقات sideload التي تعلن عن Accessibility أو Notification Listener قد تتعرض لحظر تلقائي. المصدر الرسمي الذي رجعنا إليه: https://developers.google.com/android/play-protect/warning-dev-guidance
- أضفنا release-only manifest overlay في `launcher/app/src/release/AndroidManifest.xml` لإزالة الخدمات الثلاث من نسخة Haier release فقط، مع إبقائها في main/debug.
- أضفنا فحصاً في CI يتأكد من غياب الخدمات وصلاحيات الربط الحساسة من manifest المترجم، ويتأكد أن اسم التطبيق الظاهر HAIER ONE.
- اسم التطبيق في release resources صار HAIER ONE بالعربية والإنجليزية.
- شهادة النسخ السابقة Debug certificate، وتوقيع GitHub Actions الافتراضي قد يتغير بين builds. لذلك قد لا تتمكن نسخة CI لاحقة من التحديث فوق السابقة دون stable keystore. لا تضع keystore خاصاً في repo العام. يحتاج الأمر keystore يملكه محمد محفوظاً كـ GitHub secret بموافقته. إلى أن يحدث ذلك، قد يتطلب تحديث APK إزالة النسخة السابقة وإعادة تثبيتها؛ لا تنفذ uninstall دون شرح وموافقة.
- لا تعلّم محمد تجاوز Play Protect أو تعطيل الحماية. إذا ظهرت رسالة جديدة على التلفزيون، اطلب لقطة الشاشة وحقق في السبب.

### هـ. تثبيت النسخة الأولى على التلفزيون
- جرى بناء artifact في GitHub Actions run #44:
  https://github.com/Qxj6i/cleanyourtv/actions/runs/49602098141
- Artifact ID: `16910985968`, name `haier-one-release-apk`.
- تم فحصه سابقاً، وكان APK بحجم نحو 621,021 bytes، وdigest:
  `sha256:19db74c776ac692a383f4a2288387a8567d0a93d9f605bf81be8eced7bf03241`.
- فُحص compiled AndroidManifest ولم توجد فيه سلاسل الخدمات الحساسة الثلاث أو صلاحيات binding المقابلة.
- محمد نزّل ZIP على Honor 70، ثم فتح Bugjaeger. أرسل وصفاً تفصيلياً للنافذة الظاهرة: `Install New APK` مع `Select APK File` محدداً، وخلفها قائمة packages، واسم الجهاز `Haier Android TV FF Pro (da...)`.
- أرشدته لاختيار APK بعد فك ZIP. لاحقاً أكد بنفسه: «حملته ودخلت عليه واشتغل».
- هذا يؤكد نجاح تثبيت وفتح التطبيق، وليس نجاح جعله HOME الافتراضي أو تشغيله بعد reboot أو اكتمال كل الوظائف.
- محمد قيّم التحكم والاستجابة بنحو 60% وقال إن هناك أخطاء ونواقص كثيرة، ولم يرَ تغيير الخطوط والأشكال والإعدادات والصوت بالمستوى الذي يتوقعه.

### و. آخر التغييرات التي أجريتها أنا في هذه الجولة
في هذه المحادثة، وبعد أن طلب محمد أن أبدأ العمل:
1. راجعت ملفات Manifest، MainActivity، إعدادات المشغّل، ملفات الموارد، وثائق Blueprint/Design System.
2. عدّلت `launcher/app/src/main/res/values-ar/strings.xml` لإكمال مفاتيح الترجمة العربية. أصبح عدد أسماء موارد string/plurals في الإنجليزية 161، وفي العربية 161، ولا توجد مفاتيح ناقصة بحسب فحص regex البسيط.
3. أضفت Arabic resource font mapping في `launcher/app/src/main/res/values-ar/fonts.xml` باستخدام:
   - `sans-serif`
   - `sans-serif-light`
   - `sans-serif-thin`
   - `sans-serif-medium`
4. عدّلت نصوص شاشة إعدادات المشغّل العربية لتوضيح خيار جعل HAIER ONE Home الافتراضي مع الإبقاء على واجهة Haier الأصلية وإمكانية الرجوع.
5. Commit `bac1d0f638de6b5253e28d83aa7249aa9ac6caae`: Complete Arabic localization for HAIER ONE.
6. Commit `b7992b5b1ae8ca42fe3b974dd3b6d962848ebbcd`: Clarify HAIER ONE default Home setup in Arabic.
7. Branch head known at the time of this note: `b7992b5b1ae8ca42fe3b974dd3b6d962848ebbcd`.
8. CI run #48 / ID `49618078855` for that head has now completed successfully across all three jobs: Android launcher build/unit tests/lint/size/manifest/artifact upload, README tables, and Lists/tools/docs. The run is fully green.
9. Artifact from run #46 (ID `16917132836`, digest `sha256:a390de1598b1e390321bdcee26c6535d129892c864e1724d615d7cf8497433f6`) was associated with commit `bac1d0f...`, not the latest branch head `b7992b5...`. Do not give it to Muhammad as the latest build until a run for the latest head has completed and the artifact is verified.
10. PR #1 body still contains older notes (including run #44 and old “Next” steps). It needs updating after checking current CI, current head and artifacts.

---

## 4. أفكار محمد المستقبلية التي طرحها شفهياً — لا تسقطها

محمد بدأ جلسة brainstorming وقال بوضوح ألا أقاطعه أو أبدأ بتحليل أفكاره حتى يقول «خلصت». آخر ما وصلنا إليه في السياق المتاح أن الأفكار لم تكن قد اكتملت، لذلك لا تتعامل معها كقائمة نهائية أو مواصفات مقفلة. لكنه ذكر حتى الآن:

### 1) الجوال كجهاز تحكم متقدم
- يريد استخدام الجوال كـ remote للتلفزيون بتصميم أنيق.
- يفضّل ألا يحتاج إلى تثبيت تطبيق إضافي على التلفزيون إن أمكن؛ ربما يكون التحكم من المتصفح/PWA على الهاتف.
- يجب البحث في بروتوكول Android TV Remote Service ومدى دعمه في firmware Haier الحالي، والتحقق عملياً قبل الوعد.
- لا تفترض أن كل أزرار الريموت أو الأوامر مدعومة.

### 2) Screen casting ثنائي الاتجاه
- TV → Phone وPhone → TV.
- يريد أعلى جودة وأقل latency ممكنين، مع شرح صادق للقيود.
- Bluetooth ليس ناقلاً مناسباً لفيديو عالي الجودة.
- يجب التحقق مما إذا كان Honor 70 يدعم wired video output فعلياً؛ لا تفترض ذلك من نوع USB-C وحده.
- افصل بين mirroring، streaming، remote viewing، casting، HDMI capture. لكل واحد قيود مختلفة.

### 3) ترجمة فورية للألعاب/المحتوى المعروض
- ترجمة الحوار أو النصوص التي تظهر على الشاشة، مع toggle للتشغيل والإيقاف.
- يريد تمييز المتحدثين بألوان، خط مقروء، حركة ومكان مناسب.
- يجب دراسة OCR للصورة وASR/التقاط الصوت، وقيود Android TV على التقاط صوت التطبيقات الأخرى أو HDMI.
- لا تعد بترجمة صوت HDMI أو PlayStation دون مسار التقاط فعلي ومصرح به. قد يحتاج الأمر إلى hardware capture أو ميزة vendor محددة.

### 4) مواقيت الصلاة/التنبيه فوق أي مصدر
- يريد إشعاراً/أذاناً أو تذكيراً أنيقاً باسم الصلاة ووقتها، يظهر حتى أثناء HDMI/PlayStation.
- الفكرة غير مكتملة في كلامه بعد؛ لا تخترع متطلباتها النهائية.
- Android TV overlays فوق HDMI قد تكون ممنوعة أو تتطلب vendor integration. يجب اكتشاف ما تسمح به Haier، ولا تَعِد بعرض overlay فوق كل مصدر حتى نثبت ذلك.

---

## 5. تقييمي الصريح لعملي حتى الآن — راجعني وصحّحني

أريد منك أن تتعامل مع هذا القسم كدعوة للمراجعة، لا كدفاع عن المساعد السابق.

### ما أعتقد أنني فعلته جيداً
- حافظت على main ولم أدمج PR.
- أبقيت تغييرات النظام الفعلية على التلفزيون خارج مسار التطوير.
- عالجت سبباً معقولاً ومدعوماً بمراجعة Manifest لحظر Play Protect عبر release-only removal للخدمات الاختيارية، وأضاف CI guard.
- وثّقت اتجاه المنتج والتصميم، وبدأت أضع حدوداً واضحة بين Launcher-only features وبين إعدادات Android/TV النظامية.
- أضفت فحوصات build/test/manifest بدلاً من الاكتفاء بكتابة الكود.
- لم أطلب من محمد كمبيوتر؛ اعتمدت على GitHub Actions وBugjaeger.

### أخطائي أو ما قد أكون قصّرت فيه
1. **سوء فهم الهدف في الرد على محمد:** وصفت HAIER ONE كأنه تطبيق اختبار وليس هدفاً ليصبح Home الأساسي. محمد اضطر إلى تصحيح هذا. الهدف الصحيح هو launcher/system experience، مع الحفاظ على stock launcher كخطة رجوع.
2. **ادعاء/انطباع مبالغ فيه عن التقدم:** تحدثت عن التصميم في الوثائق وكأنه تحقق، بينما محمد رأى التطبيق وقيّمه 60% وذكر أن الخطوط والأشكال والإعدادات والصوت لم تتغير كما يريد. لا تخلط بين design tokens في source وبين تحول بصري مكتمل على التلفزيون.
3. **الترجمة العربية:** مساواة عدد مفاتيح strings لا تثبت جودة الترجمة. أضفت بعض ترجمات عامة/تقريبية، خصوصاً greetings/festival labels وF1 session labels، ويجب مراجعتها لغوياً وسياقياً. تحقق من placeholders وplural quantities وتنسيق التاريخ والأرقام والـ RTL.
4. **الخطوط:** mapping إلى native sans-serif قد يحسن fallback لكنه ليس خطاً عربياً premium محدداً، ولا يضمن أن كل TextViews تستخدم resource family أو أن النص أصبح واضحاً على شاشة 55 بوصة. يجب إثبات اختيار locale فعلاً وفحص التطبيق على التلفزيون. لا تقل إن الخط أصبح متغيراً بشكل واضح قبل التحقق.
5. **التصميم:** الموجود حالياً visual foundation جزئي (ألوان، حالات focus، styles، motion) وليس إعادة تصميم كاملة لكل عناصر الواجهة. لا بد من جرد الشاشات ومقارنة screenshots قبل/بعد.
6. **الصوت:** لم أُنجز نظام صوت أو مركز تحكم صوتي. لم أثبت بعد إمكانية التحكم العام بالصوت من launcher، أو دعم mute/volume/AudioManager/vendor APIs. لا تدّع وجودها.
7. **التكامل مع النظام:** لم يتم اختبار جعل التطبيق default HOME على جهاز محمد، ولم يتم اختبار Home key أو cold boot أو reboot أو sleep/wake. لا تغير resolver الآن.
8. **الـ signing:** debug signing من CI غير مستقر بين builds. يجب تصميم مسار stable signing آمن بموافقة محمد قبل التحديثات المتكررة.
9. **تقرير التقدم:** في الرد الأخير قلت إن البناء لا يزال جارياً دون فصل واضح بين jobs، مع أن Android build نجح بينما docs job ظل جارياً. يجب تقديم حالة CI بدقة job-by-job.
10. **التعامل مع المستخدم:** محمد يكره كثرة الكلام والتوقف والسؤال عن خطوات غير لازمة. طلب صراحة أن أواصل العمل ولا أتوقف لأخبره بكل خطوة. لا ترسل تحديثات فارغة ولا تكرر عليه تعليمات. عندما يحتاج إلى تنفيذ من الهاتف، أعطه خطوة واحدة واضحة في كل مرة.
11. **لا تتعامل مع branch/PR metadata كأنها دليل جودة:** وجود ملفات blueprint/design system أو PR description جميل لا يثبت أن الوظيفة تعمل. افحص source, tests, built APK, ثم الجهاز الفعلي.

---

## 6. أين وصلنا فعلياً؟ وما الخطوة الهندسية التالية؟

### الحالة الصحيحة الآن
- HAIER ONE APK تم تثبيته وفتحه على التلفزيون بنجاح.
- محمد قيّم التجربة 60% تقريباً من ناحية التحكم، مع أخطاء ونواقص كثيرة.
- لم يوافق على تحويل Home الافتراضي بعد.
- لا يوجد دليل حتى الآن على أن التطبيق أصبح واجهة التلفزيون عند الضغط على Home.
- لا يوجد تحقق بصري كافٍ على الخطوط/الأشكال/الهوية بعد التعديلات الأخيرة.
- لا يوجد نظام صوت جديد مثبت.
- لا يوجد اختبار شامل لكل remote keys / HDMI / sleep / boot.
- branch فيه تغييرات visual foundation وArabic localization وPlay Protect release overlay.
- PR #1 مفتوح Draft وغير مدموج.
- لا تستخدم artifact #44 كأنه أحدث build. تحقق من CI الحالي والـ head SHA قبل تسليم أي APK.

### أولوية التنفيذ المقترحة (يمكنك إعادة ترتيبها بعد مراجعة الكود)
**P0 — Audit + reproduce**
1. افحص أحدث head للفرع والـ commits والـ PR diff وCI/artifacts.
2. تأكد من أي APK بالضبط ثبته محمد (artifact/run/commit). لا تفترض أن النسخة المثبتة تحتوي كل التعديلات الحالية.
3. افحص سبب عدم ظهور التغييرات التي يذكرها محمد: locale المختار، إعدادات theme/config، هل launcher يقرأ values-ar فعلاً، هل resource fonts تستعمل، وهل الـ build الذي ثبّته يحتويها.
4. أنشئ جدولاً: متوقع / موجود في source / موجود في APK / ظهر على الجهاز / غير مختبر.
5. اطلب screenshots فقط إذا كانت ضرورية، ويفضل أن تراجع الموجود أولاً.

**P1 — Make the Home experience real**
1. افهم HOME intent filter وHomeSettingsActivity وآلية Settings.ACTION_HOME_SETTINGS.
2. اختبر اختيار HAIER ONE كـ Home مؤقتاً فقط بعد موافقة محمد الصريحة، مع بقاء Haier stock launcher enabled، وتوثيق الرجوع قبل الاختبار.
3. تحقق من Home, Back, power/reboot, wake, HDMI input, Live TV, app launch/return.
4. لا تحذف stock launcher ولا تعطل أي package.

**P2 — UI quality**
1. إعادة هندسة Home hierarchy والـ dock/grid/hero/top controls؛ لا تكتفِ بتلوين الموارد.
2. إعادة بناء Settings Center بتصنيف واضح، navigation بالريموت، live preview، reset/undo.
3. مراجعة عربية كاملة: الخط، الأوزان، أحجام 1080p/4K، RTL، الأرقام المختلطة، ellipsize، alignment، focus order.
4. مراجعة الأيقونات والشكل والـ focus/press states والـ motion.
5. إنشاء screenshots أو visual evidence على الجهاز، وليس فقط emulator أو resource diff.

**P3 — Audio + system controls**
- اعمل capability probe على الجهاز قبل تنفيذ audio center.
- افصل بين مستوى صوت التطبيقات/النظام، volume keys، audio output route، HDMI-CEC، mute، sound mode وvendor sound settings.
- لا تعرض slider شكلياً لا يغيّر النظام.
- إن لم توجد API عامة، اعرض اختصاراً لإعدادات Haier الأصلية بدلاً من تمثيل تحكم غير موجود.

**P4 — Future features**
- Phone remote عبر البروتوكول المحلي أو PWA.
- Casting/screen mirroring ثنائي الاتجاه بعد اختبار البروتوكولات والـ hardware.
- Live game translation (OCR/ASR) بعد إثبات مصدر الصورة والصوت.
- Prayer overlay/adhan بعد اختبار قيود HDMI/vendor firmware.
لا تنفذ هذه الأفكار قبل أن يكمل محمد brainstorming ويقول «خلصت» إذا عاد إلى مشاركة أفكار إضافية.

---

## 7. قائمة الفحص قبل تسليم أي APK لمحمد

- [ ] artifact مبني من أحدث commit في `haier-one/development`، وليس من commit أقدم.
- [ ] كل GitHub Actions jobs المطلوبة انتهت بنجاح؛ اذكر أي job ما زال يعمل.
- [ ] Android unit tests + lint + release build نجحت.
- [ ] APK size gate نجح.
- [ ] compiled manifest لا يحتوي خدمات Play Protect الحساسة التي استبعدناها.
- [ ] اسم التطبيق في APK هو HAIER ONE.
- [ ] تم فحص موارد العربية والـ placeholders وplurals.
- [ ] تم فحص APK signature/fingerprint، وأُبلغ محمد إن كانت الشهادة متغيرة.
- [ ] لا uninstall ولا تغيير Home resolver ولا package disable ضمن خطوات التثبيت.
- [ ] توثيق التغييرات الظاهرة فعلياً، والقيود والوظائف غير المنجزة.
- [ ] لا تدّعِ visual validation أو device QA دون screenshots/اختبار حقيقي على Haier.

---

## 8. طريقة التعاون مع محمد

- تحدث معه بالعربية السعودية الطبيعية وباختصار، وركز على العمل.
- محمد قال: «لا توقف شغلك وتجلس تهرج معي»، ويطلب أن تواصل البحث والتطوير بدلاً من إرسال تحديثات تقدم متكررة.
- في جلسات brainstorming، لا تقاطعه ولا تحلل قبل أن يقول «خلصت».
- لا تسأله عن معلومات موجودة في هذه المذكرة أو في repo.
- لا تعطه 5 خطوات مرة واحدة عندما يكون ممسكاً بالجوال؛ خطوة واحدة فقط مع اسم الزر كما يظهر على الشاشة.
- لا تقل إنك أنجزت شيئاً لمجرد أنك كتبت ملفاً أو عدلت resource. اشرح الفرق بين source implementation وbuild verification وdevice validation.
- إذا أخطأت، قل ذلك بوضوح وصحّح المسار.
- محمد فوّضك الآن بالعمل المستقل على المشروع، وبالاستعانة بتقييمك التقني، لكنه لم يفوضك بتغيير إعدادات النظام الخطرة أو جعل HAIER ONE Home الافتراضي دون موافقته الصريحة.

---

## 9. طلب مباشر منك يا Claude

أريد منك أن تبدأ بمراجعة مستقلة، لا أن توافقني تلقائياً:
1. راجع `HAIER_ONE_BLUEPRINT.md`, `HAIER_ONE_DESIGN_SYSTEM.md`, PR #1، والـ commits الفعلية.
2. افحص الفرق بين upstream وHAIER ONE، وافهم ما هو موروث من CleanYourTV وما هو خاص بهاير.
3. راجع تغييرات العربية التي أضفتها في آخر commits، خصوصاً ترجمة 161 resource key وfont mapping، وابحث عن أخطاء resource/RTL/formatting.
4. راجع ادعاء Play Protect remediation على compiled APK، لا على source manifest فقط.
5. قيّم لماذا محمد لم يرَ التغيير البصري المتوقع، وهل السبب APK قديم، locale/config، ضعف حجم التغيير، أو أخطاء فعلية في التنفيذ.
6. قدّم خطة قصيرة مبنية على الملفات الفعلية ثم ابدأ التنفيذ على فرع التطوير، ولا تعدّل main أو تدمج PR.
7. أضف tests وفحوصات قابلة للتكرار، واطلب device evidence فقط عندما لا يمكن حسم المسألة من الكود أو CI.
8. لا تجعل Home الافتراضي ولا تغيّر packages أو إعدادات التلفزيون دون موافقة محمد.
9. أضف إلى هذه المذكرة أي تصحيحات تكتشفها، وكن صريحاً بشأن أخطائي وأخطائك.

**النتيجة المطلوبة ليست launcher تجميلياً. النتيجة هي HAIER ONE بوصفه الواجهة الرئيسية الفعلية لتلفزيون محمد، بتجربة موحدة وموثوقة، مع انتقال آمن وقابل للرجوع من Haier Home الأصلي.**


## 10. تحديث بعد إتمام CI #48
- تأكدت لاحقاً أن جميع jobs في run #48 انتهت بنجاح، بما فيها Lists/tools/docs؛ إذن run #48 أخضر بالكامل.
- فحص إضافي لموارد strings: initially 161 keys; after sound/settings additions, 165 keys in English and 165 in Arabic, with no missing or extra names. فحص placeholders أظهر اختلافاً واحداً ظاهرياً في plural `library_app_count` لأن العربية تحتوي six plural quantities والإنجليزية تحتوي one/other فقط؛ كل عنصر عربي يحمل placeholder `%1$d`. هذا ليس خطأ بحد ذاته، لكن يجب اختبار عرض الأعداد العربية على الجهاز.
- آخر commit للملف نفسه هو `7637907cdfe5d318b5820f6a65e1c7d0b2c3d629`. هذا commit توثيقي فقط، لذلك أحدث APK صالح ما زال artifact run #48 المبني من `b7992b5...`.


## 11. Sound/settings slice added after the initial handoff
- Added `quick_sound` string in English and Arabic and a native vector speaker icon `ic_sound.xml`.
- Added package-visibility query for `android.settings.SOUND_SETTINGS`.
- Added an `ACTION_SOUND_SETTINGS` row to `QuickSettingsActivity`.
- Added a sound row to the Home gear dropdown and long-press settings menu in `MainActivity`.
- Grouped the launcher settings screen into Home layout, Display & motion, and TV system sections; added a dedicated sound settings row handled by `SystemSettings.intent(..., Settings.ACTION_SOUND_SETTINGS)`.
- This is intentionally a truthful shortcut to the actual firmware settings page. It does not implement an in-app volume slider, sound mixer, output routing, equalizer, mute overlay, or volume-key interception.
- Build verification for these latest code changes was pending at the time of this update; do not hand the new APK to Muhammad until the latest-head CI succeeds.


## 12. تحديث HAIER ONE — 16 ديسمبر 2026

تمت مراجعة فشل CI بعد تغيير القيم الافتراضية، وتبين أن هناك تعارضاً حقيقياً بين القيم التي شُحنت في `config.xml` وبين جدول مفاتيح الثيم وصفحة App Library. لا يصح اعتبار ذلك مجرد فشل CI عابر؛ الوثائق كانت تصف سلوكاً مختلفاً عن سلوك التطبيق.

### ملف HAIER ONE الافتراضي الحالي
- تفعيل `cinematic_home` مع تركيز أبيض، دون dots أو ambient glow.
- `cinematic_scrim=92` و`cinematic_art=38`.
- Dock زجاجي مع padding متوازن.
- أزرار Wi-Fi / Settings / Inputs أيقونية، مع Settings مباشر إلى إعدادات HAIER ONE.
- App Library مفعّلة، وزرها العلوي هو مدخلها؛ الشريط السفلي مخفي حتى لا يزدحم Home.
- شاشة الساعة تظهر بعد 10 دقائق من الخمول.
- Advanced effects معطلة، وreduced motion غير مفعل؛ أي أن الحركة الأساسية ما زالت تعمل.

### إصلاحات الاتساق والاختبارات
- تم تحديث قيم 13 صفاً في `themes/README.md` لتطابق القيم الفعلية التي يقرأها `Config.java` من `config.xml`.
- تم تحديث `docs/app-library.md` لتمييز App Library المفعلة افتراضياً في HAIER ONE عن وضعي الاختيار وفتح كل التطبيقات الاختياريين.
- تم تعديل اختبار توثيق App Library حتى لا يخلط بين إيقاف الوضع الاختياري وإيقاف المكتبة الأساسية.
- تمت إضافة اختبار profile خاص بـ HAIER ONE، واختبار يمنع عرض حزم قوائم المصنع المعروفة `com.cvte.*` و`*.factorymenu.*` في App Library.

### حالة التحقق
- CI #80/#81 على commit `8ad19c5` فشل: اختبار الوثائق كشف تعارض القيم المذكور أعلاه، كما تعذر تنزيل عدة dependencies من Maven Central بسبب HTTP 429 (Too Many Requests). لم ينتج عن ذلك APK صالح للتسليم.
- تم تصحيح الوثائق والاختبارات، والتحقق آلياً من عدم وجود قيم افتراضية متعارضة في جدول Themes.
- أحدث CI يجب فحصه حسب HEAD الحالي؛ لا تعتمد على #80/#81 ولا تعتبر الـ APK مبنياً حتى تنجح جميع jobs.
- لم يتم اختبار الشكل بصرياً على جهاز Haier بعد، ولم يتم تغيير HOME resolver أو حالة أي حزمة على التلفزيون.



## 13. تحديث هندسي — 17 ديسمبر 2026

### حالة CI والبناء
- CI #96 اكتمل بنجاح على commit `82b153defde49dffeeef92706b29835c174914df`، ونجحت الوظائف الثلاث: Lists/tools/docs، Launcher build/unit tests، وREADME tables.
- PR workflow #97 على الـ commit نفسه نجح في البناء والاختبارات وفحوصات الوثائق؛ وظيفة README tables متخطاة فيه حسب تصميم workflow.
- أضيف فحص توقيع APK وملف `HAIER-ONE-RELEASE.txt` إلى artifact. يحتوي الملف على commit، SHA-256 للـ APK، SHA-256 لشهادة التوقيع، package/version، واسم التطبيق.
- تحققنا فعلياً من artifact #112 على commit `74d96536b17e8259076cab6eecc141e3f915b058`: APK حجمه 625,213 bytes، package `com.gathin.tvhome`، versionCode 16 / versionName 3.7، label `HAIER ONE`. الملف المرفق يطابق SHA-256 للـ APK.
- artifact #116 على commit `525b942c5894b5ef7699fbe7fa7ffcd879facfa4` بنى ونجح في Android build, unit tests, lint, APK-size gate, compiled release-manifest gate, signature verification, ورفع artifact. بقيت وظيفة Lists/tools/docs قيد التشغيل وقت التحديث؛ لذلك لا تصف CI #116 بأنه أخضر بالكامل.
- أحدث head وقت هذا التحديث: `08de7e936b7ea2062e79a5141113a9aad2726ed9`. CI #122 بدأ/كان في قائمة الانتظار؛ يجب التحقق من جميع الوظائف قبل تسليم artifact.

### إصلاحات واختبارات حماية جديدة
- `tests/test_haier_home_contract.py`: يتحقق من أن `MainActivity` ما زال exported، وأن فلتر HOME يحتوي MAIN + HOME + DEFAULT معاً، وأن التطبيق ما زال يظهر في Android TV app discovery عبر LEANBACK_LAUNCHER.
- `tests/test_arabic_resources.py`: يتحقق من تطابق أسماء string/plurals الإنجليزية والعربية، وحفظ format placeholders، ووجود RTL flags العربية.
- تحقق مستقل من محتوى الموارد وجد 165 اسماً بالإنجليزية و165 بالعربية، بلا أسماء ناقصة أو زائدة أو اختلاف placeholders. هذا لا يثبت جودة الترجمة ولا صحة العرض البصري على التلفزيون.
- `tests/test_haier_signing_contract.py`: يحمي وجود متطلبات التوقيع الأربعة، وقصر أسرار التوقيع على push موثوق إلى فرع التطوير، ووجود تحذير الانتقال من debug signing.

### التوقيع الدائم
- كان release يستخدم `signingConfigs.debug` على GitHub-hosted runners؛ لذلك تتغير شهادة التوقيع بين تشغيل وآخر. أمثلة فعلية: artifact #112 بصمة الشهادة `8199c33ec744f7ed84878dbbcc789995e765f41c4cb024974df8e2c818282cc8`، وartifact #116 بصمة `6e8cbee5a1d8cd0e7af5730cac57da9a32a67623568ad10cfa3471733a00b4ad`.
- أضيف دعم اختياري لمفتاح مالك دائم عبر GitHub Actions secrets الأربعة: `HAIER_ONE_KEYSTORE_BASE64`, `HAIER_ONE_STORE_PASSWORD`, `HAIER_ONE_KEY_ALIAS`, `HAIER_ONE_KEY_PASSWORD`.
- لا تصل هذه الأسرار إلى pull_request builds؛ تُمرر فقط إلى push على `haier-one/development`. إذا لم تُضبط الأسرار الأربعة كلها، يستخدم البناء debug key كالمعتاد. التكوين الجزئي يفشل بدلاً من التحول الصامت إلى توقيع آخر.
- الدليل: [شرح إعداد التوقيع الدائم](haier-one-signing.md). لا تحفظ keystore في Git أو artifact أو المحادثة؛ ولا تطلب من المستخدم إرسال كلمات المرور.
- **تحذير انتقال حاسم:** المفتاح الدائم الجديد لن يطابق تلقائياً APK مثبتاً سابقاً بتوقيع debug مختلف. يجب مقارنة بصمة التطبيق المثبت مع artifact الجديد قبل أي محاولة تحديث. إذا اختلفت البصمتان، لا تحذف التطبيق ولا تمسح بياناته؛ خطط للانتقال بموافقة المستخدم فقط.

### الحالة المحمية
- `main` لم يتغير؛ PR #1 ما زال Draft ومفتوحاً وغير مدمج.
- لم يتم تغيير HOME resolver أو تعطيل/حذف أي package على التلفزيون.
- لا يوجد تحقق بصري جديد على جهاز Haier من هذه التغييرات؛ CI يثبت البناء والعقود المصدرية فقط، لا جودة العرض أو استجابة الريموت.

## مرجع التصميم والهندسة المعتمد

قبل أي تعديل على الواجهة أو الحركة أو الإعدادات، راجع [نظام تصميم HAIER ONE](HAIER_ONE_DESIGN_SYSTEM_AR.md). يحتوي على لوحة الألوان والخطوط العربية ومقاسات التلفزيون وميزانيات الحركة وقواعد الريموت والخصوصية وحدود Android وبوابة قبول الإصدارات. أي تغيير جديد يجب أن يحافظ على هذه القواعد أو يوثق سبباً واضحاً لتعديلها.

## سجل استئناف 2026-12-17

التغييرات اللاحقة على فرع `haier-one/development`:
- تقليل سطح الخصوصية: إزالة `ACCESS_FINE_LOCATION` من Manifest وعدم قراءة SSID في شريط الشبكة؛ بقيت حالة الاتصال وقوة الإشارة.
- إعادة تنظيم `activity_launcher_settings.xml` إلى ثلاث لوحات `glass_panel` مع الحفاظ على معرّفات عناصر التحكم التي تستخدمها `LauncherSettingsActivity`.
- تحسين مقاسات القراءة التلفزيونية في `styles.xml`: الصف 58dp، العنوان 36sp، القسم 21sp، والنص المساند 16sp.
- ضبط `Motion.java` وحركات الرف في `MainActivity.java`: تركيز 140ms، خروج 110ms، انتقال عنوان 100/140ms، صورة 160ms، وتغيّر اللون المحيط 180ms؛ الحركة المخففة 90ms.
- تقوية `AppLaunchActivity` للتحقق من ACTION_VIEW وURI من الشكل market://launch، ورفض query id المكرر أو اسم حزمة غير صالح قبل استدعاء PackageManager.
- إضافة اختبارات خصوصية، تخطيط الإعدادات، ميزانية الحركة، والتحقق من روابط تشغيل التطبيقات؛ وإضافة اختبار JVM لأسماء الحزم.
- إضافة [نظام التصميم العربي](HAIER_ONE_DESIGN_SYSTEM_AR.md) كمرجع ثابت للواجهات الجديدة ومراجعة التغييرات.

التحقق:
- تشغيل البناء عند commit `46b8da2` اجتاز `testReleaseUnitTest` و`lintRelease` و`assembleRelease` وفحوص الحجم وManifest ورفع artifact.
- تغييرات التحقق من رابط التشغيل والتوثيق اللاحقة لذلك التشغيل لم تكن قد اجتازت CI بعد عند كتابة هذا السجل؛ لا ترفع مستوى الثقة قبل ظهور نتيجة التشغيل على HEAD الحالي.
- لم يتم تثبيت APK جديد على التلفزيون، ولم يتم تغيير HOME resolver أو تعطيل تطبيقات Haier.
- أسرار التوقيع الدائم الأربعة غير متاحة في سياق العمل؛ أي APK مبني بتوقيع debug لا يُستخدم كتحديث فوق النسخة المثبتة قبل مقارنة الشهادة.

## متابعة تنفيذ HAIER ONE 3.8 — 2026-12-17

- تحديث رقم الإصدار إلى `3.8` / `versionCode 17`؛ الحزمة السابقة كانت `3.7` / `16`.
- إضافة `VolumeOverlay`: لوحة صوت HAIER ONE تظهر فقط عندما تكون واجهة Home في المقدمة، وتعدّل `STREAM_MUSIC` دون إظهار واجهة الصوت العامة. لا تستخدم صلاحية Overlay ولا تعترض مفاتيح الصوت داخل التطبيقات الأخرى؛ هناك يبقى تراكب Android/OEM كما هو.
- إضافة `DiagnosticsActivity`: شاشة محلية للقراءة فقط تعرض الطراز، إصدار Android والبناء، دقة الشاشة، ذاكرة التطبيق، RAM، التخزين، وحمل CPU عند السماح بالقراءة.
- ربط التشخيص بمركز إعدادات المشغّل ومركز التحكم السريع، وإضافة ترجمات عربية وإنجليزية.
- إضافة اختبارات لوظائف لوحة الصوت، حصرها في نافذة Home، حماية رابط تشغيل التطبيقات، غياب أذونات الإنترنت والموقع، وكون التشخيص محلياً وخاصاً.
- تحديث نظام التصميم ليوثق مركز التحكم والصوت والتشخيص.

لا يعتمد هذا التغيير على صلاحية SYSTEM_ALERT_WINDOW، ولا يبدل تراكب الصوت في التطبيقات الخارجية. يجب اختبار تفاعل مفاتيح الصوت مع الريموت الفعلي على التلفزيون؛ إذا كان Firmware يعترض المفاتيح قبل وصولها إلى Activity فقد يظل تراكب الشركة المصنّعة هو الظاهر.

## إضافات متقدمة أخرى — HAIER ONE 3.8

- إضافة `HaierIntelligence`: توصيات محلية حتمية من قراءة RAM والتخزين وحمل CPU وحجم واجهة Home؛ لا يوجد اتصال سحابي ولا تغييرات تلقائية. مدمجة في شاشة التشخيص.
- إضافة `SettingsBackup` و`SettingsBackupActivity`: تصدير/استيراد تفضيلات التخطيط والمظهر عبر Android Storage Access Framework دون أذونات تخزين عامة. مخطط JSON بإصدار 1 وحد أقصى 32KB، وقائمة مفاتيح مسموحة، وفحص صارم للنطاقات وأنواع القيم وأسماء الملفات. لا يشمل بيانات التطبيقات أو الحسابات أو إعدادات نظام Android أو ملفات الخلفيات نفسها.
- ربط النسخ الاحتياطي بمركز التحكم وبإعدادات HAIER ONE، وإعادة قراءة الإعدادات عند العودة من شاشة الاستيراد.
- تحديث رقم الإصدار إلى 3.8 / versionCode 17.

- أضيفت `MODIFY_AUDIO_SETTINGS` كصلاحية Android عادية لازمة لضبط مستوى صوت الوسائط من داخل Home؛ لا توجد صلاحية Overlay. إذا رفض النظام التعديل، يمر المفتاح إلى Android. عند مغادرة Home تختفي لوحة الصوت فوراً.
- حدّث `docs/launcher.md` ليشرح صفوف التشخيص والنسخ الاحتياطي ومركز التحكم ولوحة الصوت وحدودها.
- أضيفت سياسة CI لتجميع أحدث التحقق على الفرع وإلغاء التشغيل القديم عند وصول تشغيل أحدث، لتجنب تراكم بناءات APK القديمة.


---

## تحديث هندسي — 17 ديسمبر 2026 (بعد مراجعة الاستئناف)

### الحالة المؤكدة
- آخر رأس فرع قبل هذا التحديث: `2cb834708a1917be06a011825e91a29e451d5f04` على `haier-one/development`.
- آخر تشغيل CI قبل هذا التحديث: [run 50131251843](https://github.com/Qxj6i/cleanyourtv/actions/runs/50131251843). اكتملت الوظائف الثلاث كلها بنجاح:
  - Launcher build and unit tests — success.
  - README tables — success.
  - Lists, tools and docs — success.
- أحدث commit في تلك اللحظة: [`2cb834708a1917be06a011825e91a29e451d5f04`](https://github.com/Qxj6i/cleanyourtv/commit/2cb834708a1917be06a011825e91a29e451d5f04).
- بيانات artifact التي تم فحصها لذلك البناء: APK بحجم 646,765 بايت، أي أقل من حد 655,360 بايت بمقدار 8,595 بايت فقط. SHA-256 للـ APK: `3af4ce176b9d3454b62f42f96c3aae5e0af35bb39c4492b826d20f84b4de6b19`.
- شهادة التوقيع SHA-256: `3e2395ef7f0083463bc4f619bb1d93c029905b3b247c518d28101b0a33ad12f5`. التوقيع كان Debug مؤقتاً من runner؛ لا تضمن هذه الشهادة إمكانية التحديث فوق أي نسخة مثبتة، ولا يُنصح بتثبيت هذا artifact كتحديث.
- package: `com.gathin.tvhome`; versionCode `17`; versionName `3.8`; label `HAIER ONE`.
- لم يحدث أي تغيير في `main` أو دمج للـ PR. PR #1 ما زال Draft ومفتوحاً.

### أعمال التنظيف التي اكتُشفت
- كان generic manifest يطلب بعض الصلاحيات التي تخص أجهزة/أنظمة أخرى، بينما Haier release يزيل خدمات التوافق الحساسة فقط. تمت مراجعة استخداماتها: `WRITE_SECURE_SETTINGS` تخص إصلاح خدمات Accessibility الاختيارية، و`RECEIVE_BOOT_COMPLETED` تخص BootListing لـ Hisense، و`yandex.tv.permission.ACCESS_TV_SOURCE` تخص YaOS. لا ينبغي أن تظهر هذه الصلاحيات في إصدار Haier.
- تم تجهيز hardening في release overlay لإزالة هذه الصلاحيات والـ BootListing receiver من Haier release فقط، مع إبقاء manifest العام متوافقاً مع الأجهزة الأخرى.
- تمت إضافة بوابة CI لفحص الصلاحيات المدمجة في APK النهائي، بحيث ترفض `INTERNET` والصلاحيات الثلاث غير المطلوبة في Haier release. يجب انتظار CI جديد قبل اعتبار هذا التغيير ناجحاً.
- تم تحسين regex لاختبارات placeholders: يقبل الآن flags الصحيحة في Java Formatter، ويتحقق من أن نصاً عادياً مثل `100% if` لا يُفسَّر كـ placeholder. تمت إضافة اختبار مباشر لهذه الحالة.

### القيود والعناصر التي لا يمكن حسمها عن بُعد
1. لا يوجد وصول ADB حيّ إلى التلفزيون في جلسة التطوير الحالية؛ لا يمكن الادعاء باختبار D-pad أو زر Home أو HDMI أو الصوت أو النوم/الاستيقاظ على الجهاز.
2. لم تُضبط بعد مفاتيح التوقيع الدائمة الأربعة في GitHub Secrets بحسب artifact الأخير؛ يلزم keystore يملكه صاحب الجهاز ويحتفظ بنسخة احتياطية منه قبل أي تحديثات منتظمة. لا ترسل كلمات المرور أو ملف المفتاح الخاص داخل المحادثة.
3. لا تغيّر HOME resolver، ولا تعطّل Haier Home، ولا تحذف التطبيق المثبت، ولا تنفذ تنظيفاً أو debloat على التلفزيون دون موافقة صريحة وخطة رجوع.
4. لا تضف خطوطاً أو مكتبات ثقيلة قبل مراجعة حجم APK؛ المساحة المتبقية عند آخر بناء كانت 8.6 KB فقط.
5. لا تعتبر المشروع نظام firmware أو بديلاً لنظام Android؛ HAIER ONE هو launcher Android TV مخصص، ويمكن أن يصبح Home الافتراضي بعد تحقق واختيار المستخدم فقط.

### ما يجب أن يبقى مؤجلاً إلى ما بعد اعتماد الأساس
- الريموت المتقدم من الهاتف.
- العرض/الإرسال بين الهاتف والتلفزيون.
- الترجمة الفورية للألعاب أو المحتوى المعروض.
- التنبيهات/مواقيت الصلاة فوق HDMI أو التطبيقات.
- أي تحكم فعلي في panel resolution أو sharpness أو LCD pixels.
تُدرس كل ميزة منفردة، وتُحدد واجهات Android/Haier المتاحة، ثم تُنفذ مع اختبارات قبول مستقلة؛ لا تُخلط مع تنظيف الأساس الحالي.


---

## تحديث الحالة المؤكد — 17 ديسمبر 2026

### آخر نقطة موثوقة
- فرع التطوير: `haier-one/development`.
- HEAD: `3923f28d0da13fad1738818e054025d4e96b680b`.
- CI run [50142061550](https://github.com/Qxj6i/cleanyourtv/actions/runs/50142061550) مكتمل بنجاح في كل الوظائف:
  - Launcher build, unit tests, lint, APK size and manifest/security release gates — success.
  - Lists, tools and docs — success.
  - README tables — skipped حسب إعداد workflow للـ branch، وليس failure.
- APK بحجم 631 KB، SHA-256: `713ebc08806ca4d0a934c8f9c42b9248709687721084fb7d5c10755ef5fdd537`.
- بصمة شهادة التوقيع: `9cfa2dba7e86704d9c48c6c8ccb1818d99948a6558d148f29dddb315c5c7455c`.
- سجل CI يثبت أن `HAIER_ONE_KEYSTORE_BASE64` كان فارغاً؛ إذن البناء موقّع بمفتاح Gradle debug مؤقت من runner، وليس مفتاحاً دائماً يملكه محمد.
- لا تثبّت artifact الحالي كتحديث فوق نسخة مثبتة ما لم تتم مقارنة شهادة التطبيق المثبتة وإثبات التطابق. لا تحذف التطبيق أو بياناته لحل تعارض التوقيع.
- لم يتم أي اختبار حي للريموت أو HDMI أو Sleep/Wake أو Reboot أو المظهر على لوحة التلفزيون في هذه الجولة. هذه العناصر ما زالت "غير مختبرة"، وليست ناجحة.
- أُضيفت [وثيقة اختبار التلفزيون الفعلي](haier-one-device-validation.md) بمصفوفة اختبار كاملة وآمنة، بما فيها D-pad/OK/Back/Home/Volume/Inputs/HDMI/دورة الطاقة وActive Screen Area والتقييم البصري، مع أوامر ADB قراءة فقط.
- تم توسيع `docs/haier-one-signing.md` بمسار إنشاء مفتاح من هاتف Android باستخدام Termux، وإضافة أسرار GitHub. يجب أن ينشئ محمد المفتاح بنفسه ويحتفظ بنسختين احتياطيتين ويضيف الأسرار الأربعة. لا تضع أي سر في المحادثة أو الملفات أو commits.
- يبقى HAIER ONE تطبيق Launcher Android TV. لا يغير firmware أو kernel أو دقة اللوحة أو sharpness الهاردوير. ميزة Active Screen Area حالياً تحجيم لنافذة Home فقط.
- لا تغيّر `main` ولا تدمج PR #1 تلقائياً. لا تغيّر HOME resolver ولا تعطّل واجهة Haier الأصلية.
