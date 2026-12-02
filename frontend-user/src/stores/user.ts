import { defineStore } from 'pinia';
import { ref } from 'vue';

const STORAGE_KEY = 'lilac-blog-user';

/**
 * 设备免密凭证的独立存储键
 * 与登录态分开存放：退出登录时登录态要清，但设备凭证保留，
 * 这样用户点「退出登录」后仍然可以一键免密回来
 */
const DEVICE_KEY = 'lilac-blog-device';

/**
 * 记住上次登录账号的存储键
 * 只存账号不存密码，用于下次打开登录页自动回填
 */
const ACCOUNT_KEY = 'lilac-blog-account';

/**
 * 读取设备免密凭证
 * 输入：无
 * 输出：凭证原文或 null
 */
function readDeviceToken(): string | null {
  try {
    return localStorage.getItem(DEVICE_KEY);
  } catch {
    return null;
  }
}

/**
 * 保存设备免密凭证
 * @param token 凭证原文，传 null 表示清除
 * @returns 无
 */
function saveDeviceToken(token: string | null) {
  try {
    if (token) {
      localStorage.setItem(DEVICE_KEY, token);
    } else {
      localStorage.removeItem(DEVICE_KEY);
    }
  } catch {
    // localStorage 不可用（隐私模式）时静默降级：只是失去免密能力
  }
}

/**
 * 上次登录账号的头像缓存键
 * 退出登录后本地登录态会被清空，但登录页的「一键登录」卡片仍需要展示头像，
 * 因此把头像单独缓存一份
 */
const AVATAR_KEY = 'lilac-blog-avatar';

/**
 * 读取上次登录用户的头像
 * 输入：无
 * 输出：头像 URL，没有则返回空串
 */
function readRememberedAvatar(): string {
  try {
    return localStorage.getItem(AVATAR_KEY) ?? '';
  } catch {
    return '';
  }
}

/**
 * 保存上次登录用户的头像
 * @param avatar 头像 URL，传空串表示清除
 * @returns 无
 */
function saveRememberedAvatar(avatar?: string | null) {
  try {
    if (avatar) {
      localStorage.setItem(AVATAR_KEY, avatar);
    } else {
      localStorage.removeItem(AVATAR_KEY);
    }
  } catch {
    // ignore
  }
}

/**
 * 读取上次登录账号
 * 输入：无
 * 输出：账号字符串，没有则返回空串
 */
function readRememberedAccount(): string {
  try {
    return localStorage.getItem(ACCOUNT_KEY) ?? '';
  } catch {
    return '';
  }
}

/**
 * 保存上次登录账号
 * @param account 账号，传空串表示清除
 * @returns 无
 */
function saveRememberedAccount(account: string) {
  try {
    if (account) {
      localStorage.setItem(ACCOUNT_KEY, account);
    } else {
      localStorage.removeItem(ACCOUNT_KEY);
    }
  } catch {
    // ignore
  }
}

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
   * 副作用：清空两个存储后只写其中一处，避免读到上一次的残留数据；
   *         若响应带 deviceToken 则一并保存，并记住本次登录账号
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
    // 登录接口下发的设备凭证单独保存，后续可一键免密登录
    if (user.deviceToken) {
      saveDeviceToken(user.deviceToken);
    }
    // 记住账号用于下次回填（不记密码）
    if (user.userAccount) {
      saveRememberedAccount(user.userAccount);
    }
    // 头像单独缓存：退出登录后登录页的「一键登录」卡片仍要能显示它
    if (user.avatar) {
      saveRememberedAvatar(user.avatar);
    }
  }

  /**
   * 清除登录态
   * @param clearDevice 是否同时清除设备免密凭证：用户主动退出并希望彻底失联时传 true
   * @returns 无
   * 副作用：同时清理两个存储，保证退出后不残留；
   *         头像缓存刻意保留，供登录页一键登录卡片展示
   */
  function clearLoginUser(clearDevice = false) {
    loginUser.value = null;
    localStorage.removeItem(STORAGE_KEY);
    sessionStorage.removeItem(STORAGE_KEY);
    if (clearDevice) {
      saveDeviceToken(null);
      // 彻底失联时连头像缓存一起清掉
      saveRememberedAvatar(null);
    }
  }

  return {
    loginUser,
    setLoginUser,
    clearLoginUser,
    readDeviceToken,
    readRememberedAccount,
    readRememberedAvatar,
    saveRememberedAccount,
  };
});
