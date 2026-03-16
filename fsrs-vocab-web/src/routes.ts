export type RouteConfig = {
  path: string
  component: string
  title: string
  layout: 'auth' | 'default' | 'study' | 'immersive'
  nav: boolean
  auth?: boolean
  load: () => Promise<unknown>
}

export const routes: RouteConfig[] = [
  {
    path: '/',
    component: 'page-home',
    title: '首页',
    layout: 'immersive',
    nav: true,
    auth: false,
    load: () => import('./pages/home')
  },
  {
    path: '/account',
    component: 'page-account',
    title: '账户',
    layout: 'default',
    nav: false,
    auth: true,
    load: () => import('./pages/account')
  },
  {
    path: '/account/settings',
    component: 'page-account-settings',
    title: '账户设置',
    layout: 'default',
    nav: false,
    auth: true,
    load: () => import('./pages/account-settings-page')
  },
  {
    path: '/settings',
    component: 'page-settings',
    title: '学习设置',
    layout: 'default',
    nav: true,
    auth: true,
    load: () => import('./pages/settings-studio')
  },
  {
    path: '/list',
    component: 'page-list',
    title: '单词列表',
    layout: 'default',
    nav: true,
    auth: true,
    load: () => import('./pages/list-browser-v2')
  },
  {
    path: '/study/card',
    component: 'page-study-card',
    title: '卡片模式',
    layout: 'study',
    nav: false,
    auth: true,
    load: () => import('./pages/study-card')
  },
  {
    path: '/study/a4',
    component: 'page-study-a4',
    title: 'A4 模式',
    layout: 'study',
    nav: false,
    auth: true,
    load: () => import('./pages/study-a4')
  },
  {
    path: '/dashboard',
    component: 'page-dashboard',
    title: '仪表盘',
    layout: 'default',
    nav: true,
    auth: true,
    load: () => import('./pages/dashboard')
  },
  {
    path: '/my-content',
    component: 'page-my-content',
    title: '我的内容',
    layout: 'default',
    nav: true,
    auth: true,
    load: () => import('./pages/my-content')
  },
  {
    path: '/404',
    component: 'page-not-found',
    title: '页面不存在',
    layout: 'auth',
    nav: false,
    auth: false,
    load: () => import('./pages/not-found')
  }
]

export const getRouteByPath = (path: string) => routes.find((route) => route.path === path)
