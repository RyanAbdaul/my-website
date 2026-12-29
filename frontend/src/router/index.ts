import { createRouter, createWebHistory } from 'vue-router'
import { isSignedIn } from '../lib/auth'
import { watch } from 'vue'
import { enterArea, key, lang, t } from '../lib/i18n'
import HomeView from '../views/HomeView.vue'
import PublicLayout from '../views/PublicLayout.vue'

declare module 'vue-router' {
  interface RouteMeta {
    admin?: boolean
    requiresAuth?: boolean
    title?: string
    /** The page has its content in both languages, so it doesn't load again when the language changes. */
    bothLanguages?: boolean
  }
}

/** Parts such as About's projects arrive after the page itself, so a link to them waits for a moment. */
async function sectionShown(hash: string) {
  for (let tries = 0; tries < 20 && !document.querySelector(hash); tries++) await new Promise((resolve) => setTimeout(resolve, 100))
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior(to, _from, saved) {
    if (saved) return saved
    if (to.hash) return sectionShown(to.hash).then(() => ({ el: to.hash, top: 80, behavior: 'smooth' as const }))
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      component: PublicLayout,
      children: [
        { path: '', name: 'home', component: HomeView },
        { path: 'courses', name: 'courses', component: () => import('../views/CoursesView.vue'), meta: { title: key('Courses') } },
        { path: 'courses/:courseId', name: 'course-detail', component: () => import('../views/CourseDetailView.vue') },
        {
          path: 'courses/:courseId/checkout',
          name: 'checkout',
          component: () => import('../views/CheckoutView.vue'),
          meta: { requiresAuth: true, bothLanguages: true, title: key('Checkout') },
        },
        { path: 'articles', name: 'articles', component: () => import('../views/ArticlesView.vue'), meta: { title: key('Articles') } },
        { path: 'articles/:articleId', name: 'article-detail', component: () => import('../views/ArticleDetailView.vue') },
        { path: 'videos', name: 'videos', component: () => import('../views/VideosView.vue'), meta: { title: key('Video reflections') } },
        { path: 'videos/:articleId', name: 'video-detail', component: () => import('../views/ArticleDetailView.vue') },
        { path: 'events', name: 'events', component: () => import('../views/EventsView.vue'), meta: { title: key('Events') } },
        { path: 'events/:eventId', name: 'event-detail', component: () => import('../views/EventDetailView.vue') },
        { path: 'feeds/:shortId?', name: 'feeds', component: () => import('../views/FeedsView.vue'), meta: { title: key('Feeds') } },
        { path: 'services', name: 'services', component: () => import('../views/ServicesView.vue'), meta: { bothLanguages: true, title: key('Services') } },
        { path: 'services/project/:requestId', name: 'service-project', component: () => import('../views/ServiceProjectView.vue'), meta: { bothLanguages: true, title: key('Your project') } },
        { path: 'services/pay/:requestId', name: 'service-pay', component: () => import('../views/ServicePayView.vue'), meta: { bothLanguages: true, title: key('Payment') } },
        { path: 'about', name: 'about', component: () => import('../views/AboutView.vue'), meta: { title: key('About') } },
        { path: 'about/projects/:projectId', name: 'project', component: () => import('../views/ProjectView.vue') },
        { path: 'assignments/:courseId?', name: 'assignments', component: () => import('../views/AssignmentsView.vue'), meta: { requiresAuth: true, title: key('Assignments') } },
        { path: 'paths', name: 'paths', component: () => import('../views/PathsView.vue'), meta: { title: key('Paths') } },
        { path: 'paths/:pathId/offer', name: 'path-offer', component: () => import('../views/PathOfferView.vue') },
        { path: 'paths/:pathId/checkout', name: 'path-checkout', component: () => import('../views/CheckoutView.vue'), meta: { requiresAuth: true, bothLanguages: true, title: key('Checkout') } },
        { path: 'courses/:courseId/boss', name: 'boss', component: () => import('../views/BossView.vue') },
        { path: 'bosses', name: 'bosses', component: () => import('../views/BossesView.vue'), meta: { requiresAuth: true, title: key('My bosses') } },
        { path: 'monsters', name: 'monsters', component: () => import('../views/MonstersView.vue'), meta: { requiresAuth: true, title: key('Monster album') } },
        { path: 'certificates/:certificateId', name: 'certificate', component: () => import('../views/CertificateView.vue'), meta: { bothLanguages: true, title: key('Certificate') } },
        { path: 'learn', name: 'learn', component: () => import('../views/MyLearningView.vue'), meta: { requiresAuth: true, title: key('My learning') } },
        { path: 'projects', name: 'projects', component: () => import('../views/ProjectsView.vue'), meta: { requiresAuth: true, title: key('My projects') } },
        { path: 'auth', name: 'auth', component: () => import('../views/AuthView.vue'), meta: { bothLanguages: true, title: key('Sign in') } },
        { path: ':pathMatch(.*)*', name: 'not-found', component: () => import('../views/NotFoundView.vue'), meta: { title: key('Not found') } },
      ],
    },
    {
      // The map of a path is the whole page.
      path: '/paths/:pathId',
      name: 'path',
      component: () => import('../views/PathMapView.vue'),
    },
    {
      // The course player uses the whole screen.
      path: '/courses/:courseId/content',
      name: 'course-content',
      component: () => import('../views/CoursePlayerView.vue'),
    },
    {
      // So does solving an assignment. Without an id it opens the class's first open one.
      path: '/assignments/class/:lessonId/:assignmentId?',
      name: 'assignment',
      component: () => import('../views/SolveView.vue'),
      meta: { title: key('Assignments') },
    },
    {
      // The admin panel is a separate, lazily loaded area with its own layout.
      path: '/admin',
      component: () => import('../admin/AdminLayout.vue'),
      meta: { admin: true, title: 'Admin' },
      children: [
        { path: '', name: 'admin', component: () => import('../admin/pages/TodayPage.vue') },
        { path: 'add', name: 'admin-add', component: () => import('../admin/pages/QuickAddPage.vue') },
        { path: 'events/:eventId?', name: 'admin-events', component: () => import('../admin/pages/EventsPage.vue') },
        { path: 'requests/:requestId?', name: 'admin-requests', component: () => import('../admin/pages/RequestsPage.vue') },
        { path: 'translations', name: 'admin-translations', component: () => import('../admin/pages/TranslationsPage.vue') },
        { path: 'service-prices', name: 'admin-service-prices', component: () => import('../admin/pages/ServicePricesPage.vue') },
        { path: 'pins', name: 'admin-pins', component: () => import('../admin/pages/PinsPage.vue') },
        { path: 'trash', name: 'admin-trash', component: () => import('../admin/pages/TrashPage.vue') },
        { path: 'site-status', name: 'admin-site-status', component: () => import('../admin/pages/SiteStatusPage.vue') },
        { path: 'claude', name: 'admin-claude', component: () => import('../admin/pages/ClaudePage.vue') },
        { path: 'activity', name: 'admin-activity', component: () => import('../admin/pages/ActivityPage.vue') },
        { path: 'payments/settings', name: 'admin-payment-settings', component: () => import('../admin/pages/PaymentSettingsPage.vue') },
        { path: 'payments/:paymentId?', name: 'admin-payments', component: () => import('../admin/pages/PaymentsPage.vue') },
        { path: 'submissions/:submissionId?', name: 'admin-submissions', component: () => import('../admin/pages/SubmissionsPage.vue') },
        { path: 'students/:studentId?', name: 'admin-students', component: () => import('../admin/pages/StudentsPage.vue') },
        { path: 'courses', name: 'admin-courses', component: () => import('../admin/pages/CoursesPage.vue') },
        { path: 'paths/:pathId?', name: 'admin-paths', component: () => import('../admin/pages/PathsPage.vue') },
        { path: 'projects-to-review/:submissionId?', name: 'admin-projects', component: () => import('../admin/pages/ProjectReviewsPage.vue') },
        { path: 'courses/:courseId', name: 'admin-course', component: () => import('../admin/pages/CourseBuilderPage.vue') },
        { path: 'access-codes', name: 'admin-access-codes', component: () => import('../admin/pages/AccessCodesPage.vue') },
        { path: 'articles', name: 'admin-articles', component: () => import('../admin/pages/ArticlesPage.vue') },
        { path: 'articles/new', name: 'admin-article-new', component: () => import('../admin/pages/ArticlesPage.vue') },
        { path: 'articles/:articleId', name: 'admin-article', component: () => import('../admin/pages/ArticlesPage.vue') },
        { path: 'feeds', name: 'admin-feeds', component: () => import('../admin/pages/FeedsPage.vue') },
        { path: 'portfolio', name: 'admin-portfolio', component: () => import('../admin/pages/PortfolioPage.vue') },
        { path: 'home-page', name: 'admin-home-page', component: () => import('../admin/pages/HomePageEditor.vue') },
        { path: 'social', name: 'admin-social', component: () => import('../admin/pages/SocialLinksPage.vue') },
        { path: 'profile', name: 'admin-profile', component: () => import('../admin/pages/ProfilePage.vue') },
      ],
    },
  ],
})

router.beforeEach((to) => {
  enterArea(to.path.startsWith('/admin'))
  if (to.meta.requiresAuth && !isSignedIn.value) {
    return { name: 'auth', query: { mode: 'login', redirect: to.fullPath } }
  }
})

// The file of the next page is gone after an update (or didn't arrive): open that page fresh, in the new version.
let missingFile: unknown
window.addEventListener('vite:preloadError', (event) => (missingFile = event.payload))
router.onError((error, to) => {
  if (error === missingFile) window.reloadForUpdate?.(to.fullPath)
})

const setTitle = (title: string | undefined) =>
  (document.title = title ? `${t(title)} · Ryan Abdaul` : t('Ryan Abdaul — learn programming by building'))
router.afterEach((to, from) => {
  // Query-only changes (e.g. switching lessons) keep the page's own title.
  if (to.path !== from.path) setTitle(to.meta.title)
})
watch(lang, () => router.currentRoute.value.meta.title && setTitle(router.currentRoute.value.meta.title))

export default router
