import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useShopStore } from '@/stores/shop'

/**
 * 路由表。
 * 架构约定：
 * - 商城前台是主站（/ 与 /shop/**），无需登录即可浏览；
 * - 管理后台是独立入口（/admin/login 登录，/admin/** 业务页），与学生端完全隔离；
 * - 侧边栏菜单由后端 RBAC 下发，path 与 /admin/** 路由一一对应。
 */
const routes = [
  // 根路径进入商城前台
  { path: '/', redirect: '/shop' },
  // 旧地址兼容（管理端路由已统一迁移到 /admin 前缀下）
  { path: '/login', redirect: '/shop' },
  { path: '/dashboard', redirect: '/admin/dashboard' },
  { path: '/product/:pathMatch(.*)*', redirect: (to) => '/admin' + to.fullPath },
  { path: '/order/:pathMatch(.*)*', redirect: (to) => '/admin' + to.fullPath },
  { path: '/member/:pathMatch(.*)*', redirect: (to) => '/admin' + to.fullPath },
  { path: '/marketing/:pathMatch(.*)*', redirect: (to) => '/admin' + to.fullPath },
  { path: '/system/:pathMatch(.*)*', redirect: (to) => '/admin' + to.fullPath },

  // ============ 商城前台（C端） ============
  {
    path: '/shop',
    component: () => import('@/layout/ShopLayout.vue'),
    children: [
      { path: '', component: () => import('@/views/shop/Home.vue'), meta: { title: '首页' } },
      { path: 'products', component: () => import('@/views/shop/Products.vue'), meta: { title: '全部商品' } },
      { path: 'product/:id', component: () => import('@/views/shop/ProductDetail.vue'), meta: { title: '商品详情' } },
      { path: 'cart', component: () => import('@/views/shop/Cart.vue'), meta: { title: '购物车' } },
      { path: 'checkout', component: () => import('@/views/shop/Checkout.vue'), meta: { title: '确认订单', auth: true } },
      { path: 'orders', component: () => import('@/views/shop/Orders.vue'), meta: { title: '我的订单', auth: true } },
      { path: 'coupons', component: () => import('@/views/shop/Coupons.vue'), meta: { title: '领券中心' } },
      { path: 'points', component: () => import('@/views/shop/Points.vue'), meta: { title: '积分商城' } },
      { path: 'member', component: () => import('@/views/shop/Member.vue'), meta: { title: '会员中心', auth: true } },
      { path: 'login', component: () => import('@/views/shop/Login.vue'), meta: { title: '会员登录' } }
    ]
  },

  // ============ 管理后台（B端，独立入口） ============
  {
    path: '/admin/login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '管理员登录' }
  },
  {
    path: '/admin',
    component: () => import('@/layout/index.vue'),
    children: [
      { path: 'dashboard', component: () => import('@/views/dashboard/index.vue'), meta: { perm: "dashboard:view", title: '数据看板' } },
      { path: 'product/list', component: () => import('@/views/product/list.vue'), meta: { perm: "pms:product:list", title: '商品列表' } },
      { path: 'product/edit', component: () => import('@/views/product/edit.vue'), meta: { perm: ['pms:product:create','pms:product:update'], title: '商品编辑' } },
      { path: 'product/brand', component: () => import('@/views/product/brand.vue'), meta: { perm: "pms:brand:list", title: '品牌管理' } },
      { path: 'product/category', component: () => import('@/views/product/category.vue'), meta: { perm: "pms:category:list", title: '分类管理' } },
      { path: 'product/comment', component: () => import('@/views/product/comment.vue'), meta: { perm: "pms:comment:list", title: '评价管理' } },
      { path: 'order/list', component: () => import('@/views/order/list.vue'), meta: { perm: "oms:order:list", title: '订单列表' } },
      { path: 'order/return', component: () => import('@/views/order/return.vue'), meta: { perm: "oms:return:list", title: '退款审核' } },
      { path: 'chat', component: () => import('@/views/chat/ChatWorkbench.vue'), meta: { perm: "ums:chat:list", title: '客服聊天' } },
      { path: 'member/list', component: () => import('@/views/member/list.vue'), meta: { perm: "ums:member:list", title: '会员管理' } },
      { path: 'marketing/coupon', component: () => import('@/views/marketing/coupon.vue'), meta: { perm: "sms:coupon:list", title: '优惠券管理' } },
      { path: 'marketing/content', component: () => import('@/views/marketing/content.vue'), meta: { perm: "cms:content:list", title: '内容管理' } },
      { path: 'marketing/flash', component: () => import('@/views/marketing/flash.vue'), meta: { perm: "sms:flash:list", title: '秒杀管理' } },
      { path: 'system/admin', component: () => import('@/views/system/admin.vue'), meta: { perm: "ums:admin:list", title: '管理员管理' } },
      { path: 'system/role', component: () => import('@/views/system/role.vue'), meta: { perm: "ums:role:list", title: '角色管理' } },
      { path: 'system/log', component: () => import('@/views/system/log.vue'), meta: { perm: "sys:log:list", title: '操作日志' } },
      { path: 'system/pay-config', component: () => import('@/views/system/payConfig.vue'), meta: { perm: "sys:config:list", title: '支付配置' } },
      { path: 'system/profile', component: () => import('@/views/system/profile.vue'), meta: { title: '个人中心' } }
    ]
  },

  {
    path: '/:pathMatch(.*)*',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

function hasRoutePermission(route, userStore) {
  const required = route.meta.perm
  return !required || [].concat(required).some(perm => userStore.hasPerm(perm))
}

function resolveAdminPage(path) {
  if (typeof path !== 'string' || !/^\/admin\//i.test(path)) return null
  const target = router.resolve(path)
  return target.matched[0]?.path === '/admin' && target.matched.length > 1 ? target : null
}

function firstAuthorizedMenu(menus, userStore) {
  for (const menu of menus) {
    if (menu.children?.length) {
      const target = firstAuthorizedMenu(menu.children, userStore)
      if (target) return target
    } else {
      const target = resolveAdminPage(menu.path)
      if (target?.meta.perm && hasRoutePermission(target, userStore)) return target.fullPath
    }
  }
  return null
}

function adminHome(userStore) {
  if (hasRoutePermission(router.resolve('/admin/dashboard'), userStore)) return '/admin/dashboard'
  return firstAuthorizedMenu(userStore.menus, userStore) || '/admin/system/profile'
}

router.beforeEach(async (to) => {
  const rootPath = to.matched[0]?.path
  const isAdmin = rootPath === '/admin' || to.path.startsWith('/admin')
  const brand = isAdmin || rootPath === '/admin/login' ? '青柠商城后台' : '青柠商城'
  document.title = to.meta.title ? to.meta.title + ' · ' + brand : brand

  // 商城前台：公开浏览，auth 页面要求会员登录
  if (to.path.startsWith('/shop')) {
    const shopStore = useShopStore()
    if (shopStore.token && !shopStore.info) {
      try {
        await shopStore.fetchMe()
      } catch (e) {
        shopStore.logout()
      }
    }
    if (to.meta.auth && !shopStore.token) {
      return { path: '/shop/login', query: { redirect: to.fullPath } }
    }
    return true
  }

  // 管理后台登录页
  if (rootPath === '/admin/login') {
    const userStore = useUserStore()
    if (userStore.token && userStore.info) {
      return { path: '/admin', query: to.query }
    }
    return true
  }

  // 管理后台业务页：要求管理员登录
  if (isAdmin) {
    const userStore = useUserStore()
    if (!userStore.token) {
      return { path: '/admin/login', query: { redirect: to.fullPath } }
    }
    if (!userStore.info) {
      try {
        await userStore.fetchInfo()
      } catch (e) {
        userStore.logout()
        return { path: '/admin/login' }
      }
    }
    if (rootPath === '/admin' && to.matched.length === 1) {
      const target = resolveAdminPage(to.query.redirect)
      return target && hasRoutePermission(target, userStore) ? target.fullPath : adminHome(userStore)
    }
    // 路由权限与后台菜单权限共用同一份管理员信息。
    if (!hasRoutePermission(to, userStore)) {
      ElMessage.warning('没有访问该页面的权限')
      return adminHome(userStore)
    }
    return true
  }
  return true
})

export default router
