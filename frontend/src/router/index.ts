import { createRouter, createWebHistory, type RouteLocationNormalized } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import AuthView from '../views/AuthView.vue'
import CoursesView from '../views/CoursesView.vue'
import ArticlesView from '../views/ArticlesView.vue'
import { api } from '../lib/api'
import { authToken } from '../lib/auth'

async function courseAccessGuard(to: RouteLocationNormalized) {
  const courseId = String(to.params.courseId)
  const isContentRoute = to.name === 'course-content'
  const courseDetail = { name: 'course-detail', params: { courseId } }
  const courseContent = { name: 'course-content', params: { courseId } }

  if (!authToken.value) return isContentRoute ? courseDetail : true

  try {
    const isUserEnrolled = await api<boolean>(`/enrollments/courses/${courseId}/me`)
    if (isUserEnrolled) return isContentRoute ? true : courseContent
    return isContentRoute ? courseDetail : true
  } catch {
    // An expired token should not prevent the public course-detail page from loading.
    return true
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/about',
      name: 'about',
      // route level code-splitting
      // this generates a separate chunk (About.[hash].js) for this route
      // which is lazy-loaded when the route is visited.
      component: () => import('../views/AboutView.vue'),
    },
    {
      // The admin panel is a separate, lazily loaded area with its own layout.
      path: '/admin',
      component: () => import('../admin/AdminLayout.vue'),
      meta: { admin: true },
      children: [
        { path: '', name: 'admin', component: () => import('../admin/pages/DashboardPage.vue') },
        { path: 'payments/:paymentId?', name: 'admin-payments', component: () => import('../admin/pages/PaymentsPage.vue') },
        { path: 'students/:studentId?', name: 'admin-students', component: () => import('../admin/pages/StudentsPage.vue') },
        { path: 'courses', name: 'admin-courses', component: () => import('../admin/pages/CoursesPage.vue') },
        { path: 'courses/:courseId', name: 'admin-course', component: () => import('../admin/pages/CourseBuilderPage.vue') },
        { path: 'access-codes', name: 'admin-access-codes', component: () => import('../admin/pages/AccessCodesPage.vue') },
        { path: 'articles', name: 'admin-articles', component: () => import('../admin/pages/ArticlesPage.vue') },
        { path: 'articles/new', name: 'admin-article-new', component: () => import('../admin/pages/ArticlesPage.vue') },
        { path: 'articles/:articleId', name: 'admin-article', component: () => import('../admin/pages/ArticlesPage.vue') },
        { path: 'portfolio', name: 'admin-portfolio', component: () => import('../admin/pages/PortfolioPage.vue') },
        { path: 'profile', name: 'admin-profile', component: () => import('../admin/pages/ProfilePage.vue') },
      ],
    },
    {
      path: '/auth',
      name: 'auth',
      component: AuthView,
    },
    {
      path: '/courses',
      name: 'courses',
      component: CoursesView,
    },
    {
      path: '/courses/:courseId',
      name: 'course-detail',
      component: () => import('../views/CourseDetailView.vue'),
      beforeEnter: courseAccessGuard,
    },
    {
      path: '/courses/:courseId/content',
      name: 'course-content',
      component: () => import('../views/CourseContentView.vue'),
      beforeEnter: courseAccessGuard,
    },
    {
      path: '/articles',
      name: 'articles',
      component: ArticlesView,
    },
    { path: '/articles/:articleId', name: 'article-detail', component: () => import('../views/ArticleDetailView.vue') },
  ],
})

export default router
