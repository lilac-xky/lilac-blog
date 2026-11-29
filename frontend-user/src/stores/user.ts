import { defineStore } from 'pinia';
import { ref } from 'vue';

const STORAGE_KEY = 'lilac-blog-user';

/**
 * 读取登录态
 * 输入：无
 * 输出：本地缓存的登录用户或 null
 * 说明：优先读取 localStorage（勾选「记住我」），回退 sessionStorage（本次会话有效）
 */
function readStorage(): API.LoginUserVO | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY) ?? sessionStorage.getItem(STORAGE_KEY);
    return raw ? (JSON.parse(raw) as API.LoginUserVO) : null;
  } catch {
    return null;
  }
}

/**
 * 判断当前登录态是否存放在 sessionStorage
 * 输入：无
 * 输出：true 表示这是「未勾选记住我」的临时会话
 */
function isInSessionStorage(): boolean {
  return localStorage.getItem(STORAGE_KEY) === null && sessionStorage.getItem(STORAGE_KEY) !== null;
}

// 用户信息存储
export const useUserStore = defineStore('user', () => {
  const loginUser = ref<API.LoginUserVO | null>(readStorage());

  /**
   * 写入登录态
   * @param user     登录用户（含 token）
   * @param remember 是否记住我：true 存 localStorage 长期保留，false 存 sessionStorage 关闭浏览器即失效
   * @returns 无
   * 副作用：清空两个存储后只写其中一处，避免读到上一次的残留数据
   */
  function setLoginUser(user: API.LoginUserVO, remember?: boolean) {
    // 不传 remember 时沿用该 token 当前所在的位置（没有则默认 localStorage），
    // 兼容「只更新昵称头像」的调用方，避免把用户的选择悄悄改掉
    const useLocal = remember ?? !isInSessionStorage();
    loginUser.value = user;
    localStorage.removeItem(STORAGE_KEY);
    sessionStorage.removeItem(STORAGE_KEY);
    const target = useLocal ? localStorage : sessionStorage;
    target.setItem(STORAGE_KEY, JSON.stringify(user));
  }

  /**
   * 清除登录态
   * @returns 无
   * 副作用：同时清理两个存储，保证退出后不残留
   */
  function clearLoginUser() {
    loginUser.value = null;
    localStorage.removeItem(STORAGE_KEY);
    sessionStorage.removeItem(STORAGE_KEY);
  }

  return { loginUser, setLoginUser, clearLoginUser };
});
