import { onMounted } from 'vue';
import { useUserStore } from '@/stores/user';
import { me } from '@/api/userController';

/**
 * 挂载后校验一次登录态
 * 入参：无
 * 副作用：登录态失效时清除本地缓存；有效时用服务端最新用户信息覆盖本地 store
 */
export function useValidateSession() {
  const userStore = useUserStore();

  // 静默校验：失败不弹错误提示，避免游客或已过期用户一进首页就被骚扰
  async function validate() {
    const token = userStore.loginUser?.token;
    if (!token) {
      return;
    }
    try {
      const res = await me({ silentError: true });
      const fresh = res.data?.data;
      if (!fresh) {
        return;
      }
      // 请求期间用户可能已主动退出登录，此时不能把刚清掉的登录态又写回去
      if (userStore.loginUser?.token !== token) {
        return;
      }
      // /user/me 不返回 token，必须沿用本地已有的 token 再写回
      userStore.setLoginUser({ ...fresh, token });
    } catch {
      // 认证失败已由请求拦截器清除登录态；网络抖动则保留原状态，下次进页面再校验
    }
  }

  onMounted(validate);

  return { validate };
}
