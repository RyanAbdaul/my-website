-- An example in every advice popup, always the same one: an online clothes shop. And simpler words, in Egyptian Arabic.
ALTER TABLE service_extras
    ADD COLUMN example_en TEXT,
    ADD COLUMN example_ar TEXT;

-- Each text changes only where it is still the one from V60, so whatever was edited in the admin panel stays.
UPDATE service_extras SET example_en = 'The shop stops while people want to order? I find out why and fix it. You take care of selling and shipping.',
    example_ar = 'المتجر وقف والناس عايزة تطلب؟ أنا اللي أشوف فيه إيه وأصلّحه. انت ركّز في البيع والشحن.' WHERE code = 'MANAGED';
UPDATE service_extras SET name_ar = 'أنا أتابع لك الموقع' WHERE code = 'MANAGED' AND name_ar = 'أدير الموقع بدلًا منك';
UPDATE service_extras SET text_ar = 'أحدّثه، وأصلّحه لو وقف. انت تستخدمه وبس.' WHERE code = 'MANAGED' AND text_ar = 'أتابع الموقع وأحدّثه وأصلحه إذا توقف. أنت تستخدمه فقط.';
UPDATE service_extras SET advice_ar = 'خدها لو مفيش حد حواليك بيفهم في السيرفرات. لو تقدر تتابعه بنفسك، وفّر المبلغ ده.' WHERE code = 'MANAGED' AND advice_ar = 'خذها إذا لم يكن حولك من يفهم في السيرفرات. أما إذا كنت تستطيع متابعته بنفسك، فوفّر هذا المبلغ.';
UPDATE service_extras SET example_en = 'Someone on your team deletes the photos of the new collection by mistake? We bring back yesterday''s copy, and the photos are there again.',
    example_ar = 'حد من اللي شغالين معاك مسح صور الكوليكشن الجديد بالغلط؟ نرجّع نسخة امبارح، والصور ترجع مكانها.' WHERE code = 'BACKUPS';
UPDATE service_extras SET text_ar = 'لو حاجة اتمسحت بالغلط أو الموقع باظ، نرجّع نسخة قديمة كانت شغالة. بنحتفظ بآخر 10 نسخ.' WHERE code = 'BACKUPS' AND text_ar = 'إذا حُذف شيء بالخطأ أو تعطل الموقع، نرجع إلى نسخة سابقة. نحتفظ بآخر 10 نسخ.';
UPDATE service_extras SET advice_ar = 'مهمة لو على الموقع حاجات ماتتعوضش، زي الطلبات وبيانات العملاء. لو صفحة بسيطة ونادرًا ما بتتغير، مش محتاجها.' WHERE code = 'BACKUPS' AND advice_ar = 'مهمة عندما يكون في الموقع ما لا يمكن تعويضه، مثل الطلبات وبيانات العملاء. أما الصفحة البسيطة التي نادرًا ما تتغير فلا تحتاجها.';
UPDATE service_extras SET example_en = 'Like a guard at your shop: customers come in through the front door, and no stranger gets in through the storeroom.',
    example_ar = 'زي الأمن على باب المحل: الزباين تدخل من الباب العادي، ومحدش غريب يدخل من باب المخزن.' WHERE code = 'FIREWALL';
UPDATE service_extras SET text_ar = 'بيقفل كل الأبواب، ويسيب بس اللي موقعك محتاجه. كده صعب على حد غريب يدخل.' WHERE code = 'FIREWALL' AND text_ar = 'يغلق كل الأبواب ما عدا التي يحتاجها موقعك، فيصعب على الغرباء الدخول.';
UPDATE service_extras SET advice_ar = 'ببلاش، فخده دايمًا.' WHERE code = 'FIREWALL' AND advice_ar = 'مجاني، فخذه دائمًا.';
UPDATE service_extras SET example_en = 'Imagine a thousand people walk into your shop at once, not to buy, only to block the way for customers. This keeps them outside.',
    example_ar = 'تخيّل ألف واحد دخلوا محلك مرة واحدة، مش عشان يشتروا، عشان يسدّوا الطريق على الزباين. الخدمة دي بتوقّفهم بره.' WHERE code = 'DDOS_CDN';
UPDATE service_extras SET name_ar = 'حماية من الهجمات، وصفحات أسرع' WHERE code = 'DDOS_CDN' AND name_ar = 'حماية من الهجمات وصفحات أسرع';
UPDATE service_extras SET text_ar = 'في ناس بتبعت للموقع آلاف الزيارات الوهمية لحد ما يقف. الخدمة دي بتمنعهم، وكمان بتفتح صفحاتك من مكان قريب من الزائر.' WHERE code = 'DDOS_CDN' AND text_ar = 'هناك من يرسل إلى الموقع آلاف الزيارات الوهمية حتى يتوقف. هذه الخدمة تمنعهم، وتفتح صفحاتك من مكان قريب من الزائر.';
UPDATE service_extras SET advice_ar = 'ببلاش، فخدها دايمًا.' WHERE code = 'DDOS_CDN' AND advice_ar = 'مجانية، فخذها دائمًا.';
UPDATE service_extras SET example_en = 'The shop stops in the middle of the White Friday sale? You get a message, instead of hearing it from an angry customer.',
    example_ar = 'الموقع وقف في نص تخفيضات الجمعة البيضا؟ توصلك رسالة، بدل ما تعرف من زبون زعلان.' WHERE code = 'MONITORING';
UPDATE service_extras SET name_ar = 'رسالة أول ما الموقع يقف' WHERE code = 'MONITORING' AND name_ar = 'رسالة فور توقف الموقع';
UPDATE service_extras SET text_ar = 'برنامج بيراقب الموقع طول الوقت، ويبعت لك إيميل أو رسالة لو وقف.' WHERE code = 'MONITORING' AND text_ar = 'برنامج يراقب الموقع طوال الوقت، ويرسل بريدًا أو رسالة قصيرة إذا توقف.';
UPDATE service_extras SET advice_ar = 'مفيدة لو كل ساعة وقوف بتخسّرك فلوس. لو موقع شخصي، ماتدفعش فيها.' WHERE code = 'MONITORING' AND advice_ar = 'مفيدة إذا كانت كل ساعة توقف تخسّرك مالًا، مثل متجر عليه إقبال. لا تدفع فيها لموقع شخصي.';
UPDATE service_extras SET example_en = 'The names, orders and sizes of your customers are all kept there. I make sure it works, and you never have to open it.',
    example_ar = 'أسامي زباينك وطلباتهم ومقاساتهم كلها متسجلة هناك. أنا أتابع إنها شغالة، وانت مش محتاج تفتحها.' WHERE code = 'DATABASE';
UPDATE service_extras SET text_ar = 'أنا أتابعها: أحدّثها وأسرّعها، وأرجّع البيانات لو حصلت مشكلة.' WHERE code = 'DATABASE' AND text_ar = 'أتابعها بنفسي: التحديث، والتحسين، واسترجاع البيانات عند حدوث مشكلة.';
UPDATE service_extras SET advice_ar = 'خدها لو مفيش عندك حد بيفهم في قواعد البيانات.' WHERE code = 'DATABASE' AND advice_ar = 'خذها إذا لم يكن لديك من يفهم في قواعد البيانات.';
UPDATE service_extras SET example_en = 'Like a shop with two cashiers. On a sale day they share the crowd, and if one leaves, the other keeps selling. If you''re just starting, with 20 orders a day, one cashier is enough.',
    example_ar = 'زي محل فيه كاشيرين. يوم التخفيضات الزحمة تتقسم عليهم، ولو واحد مشي، التاني يكمّل بيع. لو لسه بادئ وبيجيلك 20 طلب في اليوم، كاشير واحد كفاية.' WHERE code = 'LOAD_BALANCER';
UPDATE service_extras SET name_ar = 'سيرفرين بدل واحد' WHERE code = 'LOAD_BALANCER' AND name_ar = 'سيرفران بدلًا من واحد';
UPDATE service_extras SET text_ar = 'الزوار بيتوزعوا على سيرفرين. لو واحد وقف، التاني بيفضل فاتح الموقع. بتدفع تمن السيرفر التاني.' WHERE code = 'LOAD_BALANCER' AND text_ar = 'يتوزع الزوار على سيرفرين. إذا توقف أحدهما، يبقى الموقع مفتوحًا من الآخر. تدفع ثمن السيرفر الثاني.';
UPDATE service_extras SET advice_ar = 'مش محتاجه لو عندك سيرة ذاتية، أو موقع صفحة واحدة، أو زوار قليلين. لو عادي عندك إن الموقع يقف شوية ويرجع، سيبه. خده لو شغلك كله بيقف لما الموقع يقف.' WHERE code = 'LOAD_BALANCER' AND advice_ar = 'لا تحتاجه لسيرة ذاتية أو موقع من صفحة واحدة أو موقع زواره قليلون. إذا كان توقف الموقع لوقت قصير ثم عودته لا يضرك، فاتركه. خذه عندما يتوقف عملك إذا توقف الموقع.';
UPDATE service_extras SET example_en = 'Like putting your best-selling T-shirt on the front table, instead of fetching it from the storeroom for every customer.',
    example_ar = 'زي ما تحط التيشيرت اللي بيتباع أكتر على الترابيزة قدام، بدل ما تدخل المخزن تجيبه لكل زبون.' WHERE code = 'CACHING';
UPDATE service_extras SET name_ar = 'صفحات بتفتح أسرع' WHERE code = 'CACHING' AND name_ar = 'صفحات تفتح أسرع';
UPDATE service_extras SET text_ar = 'الموقع بيحتفظ بنسخة جاهزة من صفحاته ويعرضها على طول، بدل ما يجهّزها من الأول لكل زائر.' WHERE code = 'CACHING' AND text_ar = 'يحتفظ الموقع بنسخ جاهزة من صفحاته ويعرضها فورًا، بدلًا من تجهيزها من جديد لكل زائر.';
UPDATE service_extras SET advice_ar = 'هتحس بالفرق لما ناس كتير تدخل في نفس الوقت. الموقع الصغير سريع من غيرها.' WHERE code = 'CACHING' AND advice_ar = 'تشعر بالفرق عندما يدخل عدد كبير في نفس الوقت. الموقع الصغير سريع بدونها.';
UPDATE service_extras SET example_en = 'You print yourbrand.com on your bags and put it on Instagram, and customers open your shop with it.',
    example_ar = 'تكتب yourbrand.com على شنطة المحل وعلى إنستجرام، والزبون يفتح متجرك منه.' WHERE code = 'DOMAIN';
UPDATE service_extras SET name_ar = 'عنوان باسمك على الإنترنت' WHERE code = 'DOMAIN' AND name_ar = 'عنوان خاص باسمك';
UPDATE service_extras SET text_ar = 'الناس تكتب yourbrand.com وتوصلك على طول، بدل عنوان طويل محدش بيفتكره.' WHERE code = 'DOMAIN' AND text_ar = 'يكتب الناس yourname.com، بدلًا من عنوان طويل لا يتذكره أحد.';
UPDATE service_extras SET advice_ar = 'خده لأي موقع هتوريه لعملاء. عندك واحد خلاص؟ سيب دي، واكتب لي اسمه.' WHERE code = 'DOMAIN' AND advice_ar = 'خذه لأي موقع ستعرضه على عملاء. إذا كان لديك عنوان بالفعل، فاتركه واكتب لي اسمه.';
UPDATE service_extras SET example_en = 'A customer gets “your order is on its way”. From orders@yourbrand.com she trusts it. From an ordinary address she may think it''s a scam.',
    example_ar = 'زبونة جالها «طلبك في الطريق». لو الرسالة من orders@yourbrand.com هتطمن، ولو من إيميل عادي ممكن تفتكرها نصب.' WHERE code = 'EMAIL';
UPDATE service_extras SET name_ar = 'إيميل باسم شغلك' WHERE code = 'EMAIL' AND name_ar = 'بريد إلكتروني باسم نشاطك';
UPDATE service_extras SET text_ar = 'إيميل زي info@yourbrand.com، فالناس تثق في رسايلك أكتر. لازم يكون عندك عنوان باسمك الأول.' WHERE code = 'EMAIL' AND text_ar = 'عناوين مثل info@yourname.com، فيثق الناس في رسائلك أكثر. يحتاج إلى عنوان خاص باسمك.';
UPDATE service_extras SET advice_ar = 'مناسب لمحل أو شركة. لو موقع شخصي، إيميلك العادي كفاية.' WHERE code = 'EMAIL' AND advice_ar = 'مناسب لمتجر أو شركة. أما الموقع الشخصي فيكفيه بريدك الحالي.';
UPDATE service_extras SET example_en = 'A new hoodie arrives? You take a photo, write the price and the sizes, and it''s on the website. Sold out? You hide it yourself.',
    example_ar = 'جالك هودي جديد؟ تصوّره، وتكتب السعر والمقاسات، وينزل على الموقع. خلص من المخزن؟ تخفيه بنفسك.' WHERE code = 'ADMIN_PANEL';
UPDATE service_extras SET name_ar = 'تعدّل الموقع بنفسك' WHERE code = 'ADMIN_PANEL' AND name_ar = 'عدّل الموقع بنفسك';
UPDATE service_extras SET text_ar = 'صفحة ليك انت بس، تغيّر منها الكلام والصور والمنتجات من غير ما تكتب كود.' WHERE code = 'ADMIN_PANEL' AND text_ar = 'صفحة خاصة بك تغيّر منها النصوص والصور والمنتجات، بدون كتابة كود.';
UPDATE service_extras SET advice_ar = 'خدها لو الحاجات عندك بتتغير كتير، زي المنتجات والمقالات. لو الموقع بيفضل زي ما هو شهور، كلّمني وقت ما تحتاج تعديل.' WHERE code = 'ADMIN_PANEL' AND advice_ar = 'خذها إذا كان المحتوى يتغير كثيرًا، مثل المنتجات والمقالات. وإذا كان الموقع يبقى كما هو لشهور، فاطلب مني التعديل عند الحاجة.';
UPDATE service_extras SET example_en = 'A customer picks a dress and pays with her card while ordering, so you ship it knowing it''s paid for.',
    example_ar = 'زبونة تختار الفستان وتدفع بالفيزا وهي بتطلب، فتشحن لها وانت عارف إن الفلوس اتدفعت.' WHERE code = 'PAYMENTS';
UPDATE service_extras SET name_ar = 'الزبون يدفع من الموقع' WHERE code = 'PAYMENTS' AND name_ar = 'الدفع من داخل الموقع';
UPDATE service_extras SET text_ar = 'بالفيزا أو بمحفظة الموبايل. شركة الدفع بتاخد رسومها من كل عملية.' WHERE code = 'PAYMENTS' AND text_ar = 'بالبطاقة البنكية أو محفظة الموبايل. تأخذ شركة الدفع رسومها من كل عملية.';
UPDATE service_extras SET advice_ar = 'محتاجه لو عايز تستلم الفلوس قبل الشحن. لو زباينك بيدفعوا عند الاستلام، ممكن تأجله.' WHERE code = 'PAYMENTS' AND advice_ar = 'تحتاجه إذا كنت تبيع عبر الموقع. وإذا كان عملاؤك يدفعون عند الاستلام، فيمكن تأجيله.';
UPDATE service_extras SET example_en = 'You sell to foreigners living in Egypt, or ship abroad? They read the sizes and prices in English.',
    example_ar = 'بتبيع لأجانب عايشين في مصر، أو بتشحن بره؟ يقروا المقاسات والأسعار بالإنجليزي.' WHERE code = 'LANGUAGES';
UPDATE service_extras SET text_ar = 'الزائر يحوّل الموقع كله من لغة للتانية بضغطة.' WHERE code = 'LANGUAGES' AND text_ar = 'ينتقل الزائر بالموقع كله من لغة إلى الأخرى.';
UPDATE service_extras SET advice_ar = 'خده لو عندك عملاء مش بيقروا عربي.' WHERE code = 'LANGUAGES' AND advice_ar = 'خذه إذا كان بعض عملائك لا يقرؤون العربية.';
UPDATE service_extras SET example_en = 'Someone searches Google for “oversized hoodie Egypt”. Google has to know your website first, before it can show it to them.',
    example_ar = 'حد بيكتب في جوجل «هودي أوفر سايز في مصر». جوجل لازم يكون عارف موقعك الأول، عشان يقدر يطلّعه له.' WHERE code = 'SEO';
UPDATE service_extras SET name_ar = 'تظهر في جوجل' WHERE code = 'SEO' AND name_ar = 'الظهور في نتائج جوجل';
UPDATE service_extras SET text_ar = 'أعرّف جوجل على موقعك، وانت تشوف كام واحد بيدخل وبيتفرج على إيه.' WHERE code = 'SEO' AND text_ar = 'أعرّف جوجل بموقعك، وترى أنت عدد الزوار وما الذي يفتحونه.';
UPDATE service_extras SET advice_ar = 'مفيد لأي موقع بيدوّر على عملاء جداد. النتيجة بتبان بعد أسابيع، ومحدش يقدر يضمن لك المركز الأول.' WHERE code = 'SEO' AND advice_ar = 'مفيد لكل موقع يبحث عن عملاء جدد. تظهر النتيجة بعد أسابيع، ولا يستطيع أحد أن يضمن لك المركز الأول.';
UPDATE service_extras SET name_ar = 'قاعدة بيانات بره السيرفر، 1 جيجا' WHERE code = 'NEON_1' AND name_ar = 'قاعدة بيانات خارجية، 1 جيجابايت';
UPDATE service_extras SET name_ar = 'قاعدة بيانات بره السيرفر، 5 جيجا' WHERE code = 'NEON_5' AND name_ar = 'قاعدة بيانات خارجية، 5 جيجابايت';
UPDATE service_extras SET name_ar = 'قاعدة بيانات بره السيرفر، 10 جيجا' WHERE code = 'NEON_10' AND name_ar = 'قاعدة بيانات خارجية، 10 جيجابايت';
UPDATE service_extras SET name_ar = 'قاعدة بيانات بره السيرفر، 50 جيجا' WHERE code = 'NEON_50' AND name_ar = 'قاعدة بيانات خارجية، 50 جيجابايت';
UPDATE service_extras SET name_ar = 'قاعدة بيانات بره السيرفر، 100 جيجا' WHERE code = 'NEON_100' AND name_ar = 'قاعدة بيانات خارجية، 100 جيجابايت';

UPDATE service_packages SET text_ar = 'عرّف الناس بيك وبشغلك، واكتب مقالاتك بنفسك.'
WHERE text_ar = 'عرّف الناس بنفسك وبعملك، واكتب مقالاتك بنفسك.';
UPDATE service_packages SET features_ar = 'حكايتك وشغلك والـ CV بتاعك
مقالات تكتبها وتنزّلها بنفسك
لينكات كل حساباتك
شكله حلو على الموبايل'
WHERE features_ar = 'قصتك وأعمالك وسيرتك الذاتية
مقالات تكتبها وتنشرها بنفسك
روابط كل حساباتك
شكل جميل على الموبايل';
UPDATE service_packages SET title_ar = 'متجر للبراند بتاعك'
WHERE title_ar = 'متجر لعلامتك التجارية';
UPDATE service_packages SET text_ar = 'اعرض منتجاتك وبيعها باسمك وألوانك، بدل ما ترد على «بكام؟» في كل كومنت.'
WHERE text_ar = 'اعرض منتجاتك وبعها باسمك وألوانك.';
UPDATE service_packages SET features_ar = 'منتجات بالصور والمقاسات والأسعار
سلة شراء، وتتابع كل طلب خطوة بخطوة
أكواد خصم لزباينك
تضيف المنتجات وتعدّلها بنفسك، ببلاش'
WHERE features_ar = 'منتجات بالصور والمقاسات والأسعار
سلة مشتريات، وطلبات تتابعها خطوة بخطوة
أكواد خصم لعملائك
تضيف المنتجات وتعدّلها بنفسك، مجانًا';
UPDATE service_packages SET title_ar = 'موقع لسنتر تعليمي'
WHERE title_ar = 'موقع لمركز تعليمي';
UPDATE service_packages SET text_ar = 'الطلبة يحجزوا ويذاكروا ويسلّموا الواجب من مكان واحد.'
WHERE text_ar = 'يحجز الطلاب ويذاكرون ويسلّمون واجباتهم من مكان واحد.';
UPDATE service_packages SET features_ar = 'الكورسات والمجموعات ومواعيدها
فعاليات ليها ميعاد وعدد أماكن محدد
واجبات الطلبة يبعتوها وانت تصححها
الطالب يختار كرسيه على خريطة 3D للقاعة، والكرسي المحجوز بيتقفل على غيره'
WHERE features_ar = 'الكورسات والمجموعات ومواعيدها
فعاليات لها موعد وعدد محدد من الأماكن
واجبات يرسلها الطلاب وتصححها أنت
يختار الطالب مقعده على خريطة ثلاثية الأبعاد للقاعة، والمقعد المحجوز يُغلق أمام غيره';
UPDATE service_packages SET title_ar = 'سيستم توظيف لشركتك'
WHERE title_ar = 'نظام توظيف لشركتك';
UPDATE service_packages SET text_ar = 'تابع كل متقدم، من أول ما يملا الاستمارة لحد أول يوم شغل.'
WHERE text_ar = 'تابع كل متقدم، من أول استمارة إلى أول يوم عمل.';
UPDATE service_packages SET explain_ar = 'الـ CRM برنامج بيفتكر كل الناس اللي بتتعامل معاهم: مين هم، واتفقتوا على إيه، وإيه الخطوة الجاية. في التوظيف، الناس دول هم المتقدمين للشغل.
مثال: براند هدوم عايز يعيّن 5 بياعين، واتقدم له 200 واحد. بدل ما يدوّر في واتساب، يفتح السيستم ويعرف مين اتكلم معاه، ومين ميعاده بكرة، ومين اتقبل.'
WHERE explain_ar = 'الـ CRM برنامج يتذكر كل من تتعامل معهم: من هم، وعلى ماذا اتفقتم، وما الخطوة القادمة. في التوظيف، هؤلاء هم المتقدمون للعمل. فبدلًا من الأوراق وملفات Excel ورسائل واتساب، تجد كل شيء في مكان واحد.';
UPDATE service_packages SET explain_en = 'A CRM is a program that remembers everyone you deal with: who they are, what you agreed on, and what comes next. In hiring, those people are your applicants.
Example: a clothes brand wants 5 salespeople, and 200 people apply. Instead of searching through WhatsApp, they open the system and see who they talked to, who has an interview tomorrow, and who got the job.'
WHERE explain_en = 'A CRM is a program that remembers everyone you deal with: who they are, what you agreed on, and what comes next. In hiring, those people are your applicants. Instead of papers, Excel sheets and WhatsApp messages, everything is in one place.';
UPDATE service_packages SET features_ar = 'صفحة الناس تقدّم منها وتبعت الـ CV
كل متقدم ليه مرحلة: جديد، مقابلة، عرض، اتعيّن
مواعيد المقابلات، وتذكير قبلها
ملاحظات الفريق كله يشوفها
تقارير: أحسن متقدمين بييجوا منين، والتوظيف بياخد وقت قد إيه'
WHERE features_ar = 'صفحة يتقدم منها الناس ويرسلون سيرتهم الذاتية
لكل متقدم مرحلة: جديد، مقابلة، عرض، تم التوظيف
مواعيد المقابلات مع تذكير قبلها
ملاحظات يراها الفريق كله
تقارير: من أين يأتي أفضل المتقدمين، وكم يستغرق التوظيف';
UPDATE service_packages SET text_ar = 'بتستخدم واحد منهم، أو عايز تبدأ؟ أظبطه على طريقة شغلك.'
WHERE text_ar = 'تستخدم أحدهما أو تريد أن تبدأ؟ أرتّبه على طريقة عملك.';
UPDATE service_packages SET explain_ar = 'Zoho وJazzHR برامج جاهزة، الشركات بتدفع لها اشتراك كل شهر عشان تتابع العملاء والمتقدمين للشغل. الاشتراك بتدفعه ليهم هم، وأنا أجهّز لك البرنامج وأعلّمك تستخدمه.
مثال: براند هدوم مشترك في Zoho بس لسه بيسجل كل حاجة في Excel. أنقل له البيانات، وأرتّب الخطوات، فيشوف كل عميل وصل لفين.'
WHERE explain_ar = 'Zoho وJazzHR برنامجان جاهزان تشترك فيهما الشركات شهريًا لمتابعة العملاء والمتقدمين للوظائف. تدفع الاشتراك لهم مباشرة، وأنا أجهّز لك البرنامج وأعلّمك استخدامه.';
UPDATE service_packages SET explain_en = 'Zoho and JazzHR are ready programs that companies rent by the month to follow customers and job applicants. You pay their subscription to them. I set the program up and teach you to use it.
Example: a clothes brand pays for Zoho but still writes everything in Excel. I move the data in and arrange the steps, so they see how far they are with every customer.'
WHERE explain_en = 'Zoho and JazzHR are ready programs that companies rent by the month to follow customers and job applicants. You pay their subscription to them. I set the program up and teach you to use it.';
UPDATE service_packages SET features_ar = 'خطوات التوظيف أو البيع عندك، جوه البرنامج
استمارات ورسايل جاهزة وتقارير
نقل بياناتك القديمة من Excel أو من برنامج تاني
أعلّم فريقك يستخدمه'
WHERE features_ar = 'خطوات التوظيف أو البيع عندك، داخل البرنامج
استمارات ورسائل جاهزة وتقارير
نقل بياناتك القديمة من Excel أو من برنامج آخر
أعلّم فريقك طريقة الاستخدام';
UPDATE service_packages SET title_ar = 'شغل بيتعمل لوحده'
WHERE title_ar = 'أعمال تتم وحدها';
UPDATE service_packages SET text_ar = 'الحاجات اللي بتكررها كل يوم تحصل لوحدها.'
WHERE text_ar = 'ما تكرره كل يوم يحدث تلقائيًا.';
UPDATE service_packages SET explain_ar = 'الأتمتة (Automation) يعني برنامج يعمل الخطوات المملة بدالك، والقرار يفضل ليك.
مثال: زبونة طلبت فستان من المتجر. الطلب يتسجل في الشيت، وتوصلها رسالة تأكيد، ويوصلك تنبيه. كل ده من غير ما تكتب حاجة بإيدك.'
WHERE explain_ar = 'الأتمتة (Automation) تعني أن برنامجًا يقوم بالخطوات المملة بدلًا منك. مثلًا: يتقدم شخص لوظيفة، فيراجع البرنامج شروطك، ويرتب الطلب، ويرسل له رسالة. ويبقى القرار لك.';
UPDATE service_packages SET explain_en = 'Automation means a program does the boring steps for you, and the decisions stay yours.
Example: a customer orders a dress from the shop. The order is written in your sheet, she gets a confirmation, and you get a message. You type nothing.'
WHERE explain_en = 'Automation means a program does the boring steps for you. For example, someone applies for a job, and the program checks your conditions, sorts the application, and sends them a message. You only decide.';
UPDATE service_packages SET features_ar = 'ترتيب طلبات التوظيف حسب شروطك
دعوات المقابلات والتذكير بيها
جداول وتقارير بتتملي لوحدها
ربط برامجك ببعض، فتكتب المعلومة مرة واحدة'
WHERE features_ar = 'ترتيب طلبات التوظيف حسب شروطك
دعوات المقابلات والتذكير بها
جداول وتقارير تُملأ وحدها
ربط برامجك ببعضها، فتكتب المعلومة مرة واحدة';
