import { createRouter, createWebHistory } from 'vue-router'
import MapView from '../views/Map.vue'
import ProfileView from '../views/Profile.vue'
import AuthView from '../views/AuthView.vue'
import SettingsView from '../views/Settings.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'home',
      component: MapView
    },
    {
      path: '/profile',
      name: 'profile',
      component: ProfileView
    },
    {
      path: '/settings',
      name: 'settings',
      component: SettingsView
    },
    {
      path: '/login',
      name: 'login',
      component: AuthView
    }
  ]
})

export default router
