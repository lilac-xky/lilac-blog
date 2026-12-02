<template>
    <AuthLayout hero-title="欢迎回来" form-title="登录账号">
        <template #hero-desc>
            登录后继续你的阅读之旅。<br />
            记录生活，分享思考，连接更多读者。
        </template>
        <template #hero-extras>
            <div class="hero-badges">
                <div class="badge"><span class="dot" style="background:#52c41a"></span>收藏文章</div>
                <div class="badge"><span class="dot" style="background:#1890ff"></span>订阅作者</div>
                <div class="badge"><span class="dot" style="background:#faad14"></span>留言互动</div>
            </div>
        </template>

        <!-- 本机已绑定设备凭证时，优先给出一键登录入口，完全不用输入 -->
        <div v-if="deviceToken && !showManual" class="device-card">
            <div class="device-info">
                <div class="device-icon">
                    <!-- 优先显示上次登录用户的头像；没有头像才回退到闪电图标 -->
                    <a-avatar v-if="rememberedAvatar" :size="38" :src="rememberedAvatar" class="device-avatar" />
                    <ThunderboltOutlined v-else />
                </div>
                <div class="device-text">
                    <div class="device-title">已在此设备登录过</div>
                    <div class="device-sub">{{ rememberedAccount || '点击即可免密进入' }}</div>
                </div>
            </div>
            <a-button type="primary" size="large" block :loading="deviceLoading" class="device-btn"
                @click="handleDeviceLogin">
                {{ deviceLoading ? '登录中...' : '一键登录' }}
            </a-button>
            <a class="device-cancel" @click="forgetDevice">不是我，用其他方式登录</a>
        </div>

        <template v-if="showManual">
            <!-- 登录方式切换：密码 / 邮箱验证码 -->
            <a-tabs v-model:activeKey="loginMode" class="mode-tabs">
                <!-- 密码登录 -->
                <a-tab-pane key="password" tab="密码登录">
                    <a-form :model="formState" :rules="rules" layout="vertical" @finish="handleLogin">
                        <a-form-item label="账号" name="account">
                            <a-input v-model:value="formState.account" placeholder="请输入账号 / 邮箱" size="large"
                                allow-clear>
                                <template #prefix>
                                    <UserOutlined />
                                </template>
                            </a-input>
                        </a-form-item>

                        <a-form-item label="密码" name="password">
                            <a-input-password v-model:value="formState.password" placeholder="请输入密码" size="large"
                                allow-clear>
                                <template #prefix>
                                    <LockOutlined />
                                </template>
                            </a-input-password>
                        </a-form-item>

                        <div class="form-row">
                            <a-checkbox v-model:checked="remember">记住我</a-checkbox>
                            <router-link to="/forgot-password" class="link-forgot">忘记密码？</router-link>
                        </div>

                        <a-form-item>
                            <a-button type="primary" html-type="submit" size="large" block :loading="loading"
                                class="auth-submit-btn">
                                登 录
                            </a-button>
                        </a-form-item>
                    </a-form>
                </a-tab-pane>

                <!-- 邮箱验证码登录：不需要输入密码 -->
                <a-tab-pane key="code" tab="邮箱验证码">
                    <a-form :model="codeForm" :rules="codeRules" layout="vertical" @finish="handleCodeLogin">
                        <a-form-item label="邮箱" name="email">
                            <a-input v-model:value="codeForm.email" placeholder="请输入注册邮箱" size="large" allow-clear>
                                <template #prefix>
                                    <MailOutlined />
                                </template>
                            </a-input>
                        </a-form-item>

                        <a-form-item label="验证码" name="code">
                            <div class="code-row">
                                <a-input v-model:value="codeForm.code" placeholder="请输入邮箱验证码" size="large"
                                    allow-clear class="code-input">
                                </a-input>
                                <a-button size="large" class="code-btn" :disabled="sendingCode || countdown > 0"
                                    :loading="sendingCode" @click="handleSendCode">
                                    {{ countdown > 0 ? `${countdown}s 后重试` : '发送验证码' }}
                                </a-button>
                            </div>
                        </a-form-item>

                        <div class="form-row">
                            <a-checkbox v-model:checked="remember">记住我</a-checkbox>
                        </div>

                        <a-form-item>
                            <a-button type="primary" html-type="submit" size="large" block :loading="codeLoading"
                                class="auth-submit-btn">
                                登 录
                            </a-button>
                        </a-form-item>
                    </a-form>
                </a-tab-pane>
            </a-tabs>

            <!-- 有设备凭证时，允许退回一键登录卡片 -->
            <a v-if="deviceToken" class="back-link" @click="showManual = false">返回一键登录</a>

            <div class="auth-form-footer">
                还没有账号？
                <router-link to="/register" class="auth-link-primary">立即注册</router-link>
            </div>
        </template>
    </AuthLayout>
</template>

<!--
  Login：前台登录页
  - 复用 AuthLayout 外壳（左侧 hero + 右侧表单）
  - 支持三种登录方式：
      1) 密码登录：传统账号 + 密码
      2) 邮箱验证码登录：不需要输入密码，验证码 5 分钟有效，60 秒重发限制
      3) 设备一键登录：本机存有长期凭证时直接展示，点击即进入
  - 登录成功后会回跳到 query.redirect 指定的来源路径，未指定则回首页
  - 会记住上次登录的账号（不记密码），下次自动回填
-->
<script setup lang="ts">
import { reactive, ref, onMounted, onUnmounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { message } from 'ant-design-vue';
import {
    UserOutlined,
    LockOutlined,
    MailOutlined,
    ThunderboltOutlined,
} from '@ant-design/icons-vue';
import type { Rule } from 'ant-design-vue/es/form';
import { login, loginByCode, loginByDevice, sendLoginCode } from '@/api/userController';
import { useUserStore } from '@/stores/user';
import AuthLayout from '@/components/AuthLayout.vue';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();

// 登录方式：password = 账号密码，code = 邮箱验证码
const loginMode = ref<'password' | 'code'>('password');
// 密码登录相关状态
const loading = ref(false);
const remember = ref(true);
// 验证码登录相关状态
const codeLoading = ref(false);
const sendingCode = ref(false);
const countdown = ref(0);
// 设备一键登录状态
const deviceLoading = ref(false);
// 本机保存的设备凭证；有值时优先展示一键登录
const deviceToken = ref<string | null>(null);
// 记住的上次登录账号，用于回填
const rememberedAccount = ref('');
// 上次登录用户的头像，用于一键登录卡片展示
const rememberedAvatar = ref('');
// 是否展开手动登录表单（设备卡片存在时默认收起）
const showManual = ref(false);

let countdownTimer: ReturnType<typeof setInterval> | null = null;

// 密码登录表单状态
const formState = reactive<API.UserLoginRequest>({
    account: '',
    password: '',
});

// 验证码登录表单状态
const codeForm = reactive<API.CodeLoginRequest>({
    email: '',
    code: '',
});

// 密码登录校验规则
const rules: Record<string, Rule[]> = {
    account: [
        { required: true, message: '请输入账号或邮箱', trigger: 'blur' },
        { max: 50, message: '账号不能超过 50 个字符', trigger: 'blur' },
    ],
    password: [
        { required: true, message: '请输入密码', trigger: 'blur' },
        { min: 6, max: 20, message: '密码长度需在 6-20 个字符之间', trigger: 'blur' },
    ],
};

// 验证码登录校验规则
const codeRules: Record<string, Rule[]> = {
    email: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' },
    ],
    code: [
        { required: true, message: '请输入邮箱验证码', trigger: 'blur' },
        { len: 6, message: '验证码为 6 位数字', trigger: 'blur' },
    ],
};

/**
 * 登录成功后的统一收尾
 * @param data     登录接口返回的用户信息（含 token 与可能的 deviceToken）
 * @param useStore 是否写入 localStorage（记住我）
 * @returns 无
 * 副作用：写入登录态并跳转到来源页
 */
function afterLoginSuccess(data: API.LoginUserVO, useStore: boolean) {
    userStore.setLoginUser(data, useStore);
    deviceToken.value = data.deviceToken ?? userStore.readDeviceToken();
    message.success('登录成功');
    const redirect = route.query.redirect;
    router.replace(typeof redirect === 'string' ? redirect : '/');
}

// 密码登录
async function handleLogin() {
    loading.value = true;
    try {
        const res = await login({
            account: formState.account,
            password: formState.password,
            rememberMe: remember.value,
        });
        if (res.data?.data) {
            afterLoginSuccess(res.data.data, remember.value);
        }
    } catch (err) {
        // 错误提示已由请求拦截器统一处理
    } finally {
        loading.value = false;
    }
}

// 启动 60 秒重发倒计时
function startCountdown() {
    countdown.value = 60;
    countdownTimer = setInterval(() => {
        countdown.value -= 1;
        if (countdown.value <= 0 && countdownTimer) {
            clearInterval(countdownTimer);
            countdownTimer = null;
        }
    }, 1000);
}

// 发送登录验证码
async function handleSendCode() {
    const email = codeForm.email?.trim();
    if (!email) {
        message.warning('请先输入邮箱');
        return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        message.warning('邮箱格式不正确');
        return;
    }
    sendingCode.value = true;
    try {
        const res = await sendLoginCode({ email });
        if (res.data?.data) {
            message.success('验证码已发送，请查收邮件');
            startCountdown();
        }
    } catch (err) {
        // 错误提示已由请求拦截器统一处理
    } finally {
        sendingCode.value = false;
    }
}

// 邮箱验证码登录：全程不需要输入密码
async function handleCodeLogin() {
    codeLoading.value = true;
    try {
        const res = await loginByCode({
            email: codeForm.email?.trim(),
            code: codeForm.code?.trim(),
            rememberMe: remember.value,
        });
        if (res.data?.data) {
            afterLoginSuccess(res.data.data, remember.value);
        }
    } catch (err) {
        // 错误提示已由请求拦截器统一处理
    } finally {
        codeLoading.value = false;
    }
}

// 设备凭证一键登录
async function handleDeviceLogin() {
    if (!deviceToken.value) {
        return;
    }
    deviceLoading.value = true;
    try {
        // 设备凭证登录固定按「记住我」建会话，无需传 rememberMe
        const res = await loginByDevice({
            deviceToken: deviceToken.value,
        });
        if (res.data?.data) {
            afterLoginSuccess(res.data.data, true);
        }
    } catch {
        // 凭证失效：清掉本地凭证并展开手动登录，让用户换个方式登进来
        userStore.clearLoginUser(true);
        deviceToken.value = null;
        showManual.value = true;
        message.warning('设备凭证已失效，请重新登录一次');
    } finally {
        deviceLoading.value = false;
    }
}

/**
 * 放弃本机设备凭证
 * @returns 无
 * 副作用：清除本地凭证并展开手动登录
 */
function forgetDevice() {
    userStore.clearLoginUser(true);
    deviceToken.value = null;
    showManual.value = true;
}

// 进入页面时读取本机凭证与上次账号，账号自动回填（不记密码）
onMounted(() => {
    deviceToken.value = userStore.readDeviceToken();
    rememberedAccount.value = userStore.readRememberedAccount();
    // 头像单独缓存，退出登录后仍能在一键登录卡片上显示
    rememberedAvatar.value = userStore.readRememberedAvatar() || userStore.loginUser?.avatar || '';
    // 没有设备凭证时必须直接展示表单；有凭证时先展示一键登录卡片
    showManual.value = !deviceToken.value;
    if (rememberedAccount.value) {
        formState.account = rememberedAccount.value;
        // 账号看起来像邮箱时，顺手填到验证码登录那一栏
        if (rememberedAccount.value.includes('@')) {
            codeForm.email = rememberedAccount.value;
        }
    }
});

// 离开页面时清理定时器，避免内存泄漏
onUnmounted(() => {
    if (countdownTimer) clearInterval(countdownTimer);
});
</script>

<style scoped>
.hero-badges {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
}

.badge {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 6px 14px;
    background: rgba(255, 255, 255, 0.05);
    border: 1px solid var(--border-soft);
    border-radius: var(--radius-pill);
    font-size: 13px;
    color: var(--text-secondary);
    backdrop-filter: blur(8px);
}

.badge .dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    box-shadow: 0 0 8px currentColor;
}

.form-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
    font-size: 13px;
}

.link-forgot {
    color: var(--text-secondary);
    cursor: pointer;
    transition: color 0.2s;
}

.link-forgot:hover {
    color: var(--accent);
}

/* 设备一键登录卡片：仅当本机存有长期凭证时出现，优先级高于手动表单 */
.device-card {
    padding: 18px;
    margin-bottom: 20px;
    border: 1px solid rgba(var(--accent-rgb), 0.35);
    border-radius: var(--radius-md, 12px);
    background: rgba(var(--accent-rgb), 0.06);
}

.device-info {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 14px;
}

.device-icon {
    width: 38px;
    height: 38px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 50%;
    background: rgba(var(--accent-rgb), 0.15);
    color: var(--accent);
    font-size: 18px;
}

/* 一键登录卡片上的用户头像：铺满圆形区域，去掉默认底色 */
.device-avatar {
    border-radius: 50%;
    background: transparent;
}

.device-text {
    min-width: 0;
}

.device-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
}

.device-sub {
    font-size: 12px;
    color: var(--text-secondary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.device-btn {
    height: 44px !important;
    border-radius: var(--radius-sm) !important;
    font-weight: 600;
}

.device-cancel {
    display: block;
    margin-top: 10px;
    text-align: center;
    font-size: 12px;
    color: var(--text-muted);
    cursor: pointer;
}

.device-cancel:hover {
    color: var(--accent);
}

/* 登录方式切换标签：去掉选中态的粗下划线，保持与整体风格一致 */
.mode-tabs :deep(.ant-tabs-nav) {
    margin-bottom: 18px;
}

.mode-tabs :deep(.ant-tabs-tab) {
    font-size: 14px;
}

/* 验证码输入行：输入框自适应，按钮固定宽度 */
.code-row {
    display: flex;
    gap: 10px;
}

.code-input {
    flex: 1;
}

.code-btn {
    flex-shrink: 0;
    min-width: 120px;
    border-radius: var(--radius-pill) !important;
    background: rgba(var(--accent-rgb), 0.12) !important;
    border-color: rgba(var(--accent-rgb), 0.4) !important;
    color: var(--accent) !important;
}

.code-btn:hover:not(:disabled) {
    background: rgba(var(--accent-rgb), 0.2) !important;
    color: #fff !important;
}

.back-link {
    display: block;
    margin-bottom: 16px;
    text-align: center;
    font-size: 13px;
    color: var(--text-secondary);
    cursor: pointer;
}

.back-link:hover {
    color: var(--accent);
}
</style>
