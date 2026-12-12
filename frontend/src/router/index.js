import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

import HomeView from '../views/HomeView.vue'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'
import ProfileView from '../views/ProfileView.vue'
import AdminMailboxView from '../views/AdminMailboxView.vue'
import AdminReviewerImportView from '../views/AdminReviewerImportView.vue'
import AdminExpertView from '../views/AdminExpertView.vue'
import PublicMailboxView from '../views/PublicMailboxView.vue'
import MyMailView from '../views/MyMailView.vue'
import ReviewerProfileView from '../views/ReviewerProfileView.vue'
import ReviewerWorkbenchView from '../views/ReviewerWorkbenchView.vue'
import ReviewAssignmentView from '../views/ReviewAssignmentView.vue'
import AdminPapersView from '../views/AdminPapersView.vue'
import AdminPaperDetailView from '../views/AdminPaperDetailView.vue'
import AdminReviewPlanView from '../views/AdminReviewPlanView.vue'
import AdminStatsView from '../views/AdminStatsView.vue'
import AdminAlertsView from '../views/AdminAlertsView.vue'
import PapersListView from '../views/PapersListView.vue'
import PaperEditView from '../views/PaperEditView.vue'
import PaperDetailView from '../views/PaperDetailView.vue'
import CfpView from '../views/CfpView.vue'
import ExpertsView from '../views/ExpertsView.vue'
import ReportsView from '../views/ReportsView.vue'
import ScheduleView from '../views/ScheduleView.vue'
import NoticesView from '../views/NoticesView.vue'
import AttendeeRegisterView from '../views/AttendeeRegisterView.vue'
import AdminContentView from '../views/AdminContentView.vue'
import AdminRegistrationsView from '../views/AdminRegistrationsView.vue'
import AdminAssignmentPolicyView from '../views/AdminAssignmentPolicyView.vue'
import NotificationsView from '../views/NotificationsView.vue'
import ReviewerBiddingView from '../views/ReviewerBiddingView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    { path: '/login', name: 'login', component: LoginView },
    { path: '/register', name: 'register', component: RegisterView },
    { path: '/mailbox', name: 'public-mailbox', component: PublicMailboxView },
    // 公共前台：无需登录即可访问
    { path: '/cfp', name: 'cfp', component: CfpView },
    { path: '/experts', name: 'experts', component: ExpertsView },
    { path: '/reports', name: 'reports', component: ReportsView },
    { path: '/schedule', name: 'schedule', component: ScheduleView },
    { path: '/notices', name: 'notices', component: NoticesView },
    { path: '/attendee-register', name: 'attendee-register', component: AttendeeRegisterView },
    {
      path: '/mail/my',
      name: 'my-mail',
      component: MyMailView,
      meta: { requiresAuth: true }
    },
    {
      path: '/profile',
      name: 'profile',
      component: ProfileView,
      meta: { requiresAuth: true }
    },
    {
      path: '/reviewer/profile',
      name: 'reviewer-profile',
      component: ReviewerProfileView,
      meta: { requiresAuth: true, roles: ['REVIEWER'] }
    },
    {
      path: '/reviewer/workbench',
      name: 'reviewer-workbench',
      component: ReviewerWorkbenchView,
      meta: { requiresAuth: true, roles: ['REVIEWER'] }
    },
    {
      path: '/reviewer/bidding',
      name: 'reviewer-bidding',
      component: ReviewerBiddingView,
      meta: { requiresAuth: true, roles: ['REVIEWER'] }
    },
    {
      path: '/notifications',
      name: 'notifications',
      component: NotificationsView,
      meta: { requiresAuth: true }
    },
    {
      path: '/reviewer/assignments/:id',
      name: 'reviewer-assignment',
      component: ReviewAssignmentView,
      meta: { requiresAuth: true, roles: ['REVIEWER'] }
    },
    {
      path: '/papers',
      name: 'papers',
      component: PapersListView,
      meta: { requiresAuth: true }
    },
    {
      path: '/papers/new',
      name: 'paper-new',
      component: PaperEditView,
      meta: { requiresAuth: true }
    },
    {
      path: '/papers/:id/edit',
      name: 'paper-edit',
      component: PaperEditView,
      meta: { requiresAuth: true }
    },
    {
      path: '/papers/:id',
      name: 'paper-detail',
      component: PaperDetailView,
      meta: { requiresAuth: true }
    },
    {
      path: '/admin/papers',
      name: 'admin-papers',
      component: AdminPapersView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/papers/:id/assignments',
      name: 'admin-review-plan',
      component: AdminReviewPlanView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/papers/:id',
      name: 'admin-paper-detail',
      component: AdminPaperDetailView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/stats',
      name: 'admin-stats',
      component: AdminStatsView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/alerts',
      name: 'admin-alerts',
      component: AdminAlertsView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/mailbox',
      name: 'admin-mailbox',
      component: AdminMailboxView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/reviewers/import',
      name: 'admin-reviewer-import',
      component: AdminReviewerImportView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/experts',
      name: 'admin-experts',
      component: AdminExpertView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/content',
      name: 'admin-content',
      component: AdminContentView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/registrations',
      name: 'admin-registrations',
      component: AdminRegistrationsView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    {
      path: '/admin/assignment-policy',
      name: 'admin-assignment-policy',
      component: AdminAssignmentPolicyView,
      meta: { requiresAuth: true, roles: ['ADMIN'] }
    },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (!auth.loaded) {
    await auth.fetchMe()
  }

  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.meta.roles && !to.meta.roles.some((role) => auth.roles.includes(role))) {
    return { name: 'home' }
  }

  if ((to.name === 'login' || to.name === 'register') && auth.isLoggedIn) {
    return { name: 'profile' }
  }

  return true
})

export default router
