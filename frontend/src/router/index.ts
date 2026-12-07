import { createRouter, createWebHistory } from 'vue-router'
import ActivityDetailView from '@/views/ActivityDetailView.vue'
import ActivityListView from '@/views/ActivityListView.vue'
import CreateActivityView from '@/views/CreateActivityView.vue'

export const routes = [
  {
    path: '/',
    name: 'activity-list',
    component: ActivityListView,
  },
  {
    path: '/create',
    name: 'create-activity',
    component: CreateActivityView,
  },
  {
    path: '/activities/:id',
    name: 'activity-detail',
    component: ActivityDetailView,
    props: true,
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

export default router
