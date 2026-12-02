import axios from 'axios';
import { message } from 'ant-design-vue';
import { useUserStore } from '@/stores/user';

const request = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || '',
    timeout: 60000,
    withCredentials: false,
});

// 请求拦截器
request.interceptors.request.use(
    (config) => {
        const store = useUserStore();
        const token = store.loginUser?.token;
        if (token) {
            config.headers.set('user-token', token);
        }
        // 带上本机设备凭证原文，供「登录设备管理」标注哪条记录是本机；
        // 该头不参与鉴权，缺失也不影响其他接口
        const deviceToken = store.readDeviceToken();
        if (deviceToken) {
            config.headers.set('X-Device-Token', deviceToken);
        }
        return config;
    },
    (error) => Promise.reject(error)
);

const AUTH_FAIL_CODES = new Set([401, 400001]);

// 响应拦截器
request.interceptors.response.use(
    (response) => {
        const { data, config } = response;
        if (data.code !== 200) {
            if (AUTH_FAIL_CODES.has(data.code)) {
                useUserStore().clearLoginUser();
            }
            if (!(config as any)?.silentError) {
                message.error(data.msg || '请求出错');
            }
            return Promise.reject(data);
        }
        return response;
    },
    (error) => {
        const config = error.config;
        const data = error.response?.data;
        const code = data?.code;
        const msg = data?.msg || error.message || '网络请求出错';
        if (code && AUTH_FAIL_CODES.has(code)) {
            useUserStore().clearLoginUser();
        }
        if (!(config as any)?.silentError) {
            message.error(msg);
        }
        return Promise.reject(error);
    }
);

export default request;
