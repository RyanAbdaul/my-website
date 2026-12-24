import type { PriceLine, ServiceKind } from '@/lib/types'

/** A starting point for what you agree with a client. You edit it before saving. */
const TEXTS = {
  en: {
    website: ['The pages and features in your description', 'It works on phones and computers'],
    WEBSITE_CODE: 'All the code: front end, back end and database design',
    WEBSITE_HANDOVER: 'It goes online on your server, and I show you how to run it',
    WEBSITE_MANAGED: 'It goes online, and I keep it running and up to date',
    BUG_FIX: ['The bug you described, found and fixed', 'A short note about what was wrong'],
    FEATURE: ['The feature you described, built into your project', 'A short note about how to use it'],
    CUSTOM: ['What you described, set up and working', 'I show you how to use it'],
    HOST_FRONTEND: ['Your front end online, with a secure address (HTTPS)', 'New versions when you send them'],
    HOST_WEBSITE: ['Your website online on the server you chose, with a secure address (HTTPS)', 'Moving your data, if it is online somewhere now'],
    HOST_DATABASE: ['Your database online, and the details to connect to it', 'Moving your data, if you have some'],
    notHosting: 'Not included: changing your code, and fixing bugs that were already there.',
    not: 'Not included: writing your texts, and new features you ask for later.',
    refund: "In the first 7 days after you pay, if I haven't started, you get everything back. After that, you get back the part of my work I haven't done yet, but the server money doesn't come back. A web address (domain) that was already bought never comes back.",
  },
  ar: {
    website: ['الصفحات والحاجات اللي كتبتها في وصفك', 'الموقع يشتغل على الموبايل والكمبيوتر'],
    WEBSITE_CODE: 'الكود كله: الصفحات اللي الناس بتشوفها، والجزء اللي بيشتغل على السيرفر، وتصميم قاعدة البيانات',
    WEBSITE_HANDOVER: 'أنشره على سيرفرك، وأعلّمك تتابعه إزاي',
    WEBSITE_MANAGED: 'أنشره على الإنترنت، وأتابع تشغيله وتحديثه',
    BUG_FIX: ['أعرف سبب المشكلة اللي وصفتها وأصلّحها', 'أكتب لك باختصار المشكلة كانت إيه'],
    FEATURE: ['أضيف الحاجة اللي وصفتها جوه مشروعك', 'أكتب لك باختصار تستخدمها إزاي'],
    CUSTOM: ['أجهّز اللي وصفته لحد ما يشتغل', 'أعلّمك تستخدمه إزاي'],
    HOST_FRONTEND: ['أنشر صفحات موقعك على الإنترنت بعنوان آمن (HTTPS)', 'أنشر النسخ الجديدة لما تبعتها'],
    HOST_WEBSITE: ['أنشر موقعك على السيرفر اللي اخترته بعنوان آمن (HTTPS)', 'أنقل بياناتك، لو الموقع منشور في مكان تاني دلوقتي'],
    HOST_DATABASE: ['أشغّل قاعدة بياناتك، وأبعت لك بيانات الاتصال بيها', 'أنقل بياناتك، لو عندك بيانات'],
    notHosting: 'مش داخل في الاتفاق: تعديل الكود، وإصلاح مشاكل كانت موجودة قبل كده.',
    not: 'مش داخل في الاتفاق: كتابة النصوص، والحاجات الجديدة اللي تطلبها بعدين.',
    refund: 'في أول 7 أيام بعد الدفع، لو أنا لسه مابدأتش الشغل، فلوسك ترجع لك كلها. بعد كده، يرجع لك تمن الجزء اللي لسه ماتعملش من شغلي، بس فلوس السيرفر مش بترجع. ولو عنوان الموقع (الدومين) اتشرى خلاص، تمنه مش بيرجع.',
  },
}

/** `lines`: the server and extras they chose, so the list says exactly what they pay for. */
export function usualTerms(service: ServiceKind, language: 'en' | 'ar', lines: PriceLine[]) {
  const texts = TEXTS[language]
  const own = texts[service]
  const chosen = lines.filter((line) => line.code !== 'SETUP' && line.code !== 'WORK').map((line) => line[language])
  const items = [...(typeof own === 'string' ? [...texts.website, own] : own), ...chosen]
  return { included: [...items.map((item) => `- ${item}`), '', service.startsWith('HOST_') ? texts.notHosting : texts.not].join('\n'), changeRounds: 2, refundRule: service === 'WEBSITE_CODE' || service === 'HOST_FRONTEND' ? '' : texts.refund }
}
