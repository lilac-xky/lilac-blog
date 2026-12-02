<template>
    <div class="device-panel">
        <a-spin :spinning="loading">
            <div v-if="!devices.length && !loading" class="empty">
                暂无已登录设备
            </div>

            <div v-for="item in devices" :key="item.id" class="device-item">
                <div class="device-left">
                    <div class="device-icon">
                        <!-- 本机用当前登录用户的头像，其他设备统一用设备图标 -->
                        <a-avatar v-if="item.current && currentAvatar" :size="36" :src="currentAvatar"
                            class="device-avatar" />
                        <LaptopOutlined v-else />
                    </div>
                    <div class="device-meta">
                        <div class="device-name">
                            {{ item.deviceName || '未知设备' }}
                            <a-tag v-if="item.current" color="blue" class="device-now">本机</a-tag>
                        </div>
                        <div class="device-time">
                            最近使用：{{ formatFromNow(item.lastUsedTime) }}
                        </div>
                    </div>
                </div>
                <!-- 本机不允许移除：移除会把自己直接踢下线 -->
                <a-tooltip :title="item.current ? '不能移除当前正在使用的设备' : ''">
                    <a-button type="link" danger size="small" :disabled="item.current"
                        :loading="removingId === item.id" @click="handleRemove(item)">
                        移除
                    </a-button>
                </a-tooltip>
            </div>
        </a-spin>
    </div>
</template>

<!--
  DeviceManager：登录设备管理
  - 列出当前账号所有保持着免密登录的设备
  - 支持逐个移除；移除后该设备立即失去一键登录能力
  - 「本机」由 /user/device/list 根据 X-Device-Token 请求头判断
-->
<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { message, Modal } from 'ant-design-vue';
import { LaptopOutlined } from '@ant-design/icons-vue';
import { listDevices, removeDevice } from '@/api/userController';
import { useUserStore } from '@/stores/user';
import { useDateFormat } from '@/composables/useDateFormat';

const userStore = useUserStore();
// 直接取 store 的 ref（不要解包成快照），否则头像更新后这里不会重新渲染
const currentAvatar = computed(() => userStore.loginUser?.avatar);
// 后端时间是 ISO 字符串，统一用 dayjs 处理，避免手写 replace 破坏时区格式
const { formatFromNow } = useDateFormat();
const devices = ref<API.UserDeviceVO[]>([]);
const loading = ref(false);
// 正在移除的设备 id，用于按钮 loading，避免重复点击
const removingId = ref<number | null>(null);

/**
 * 拉取设备列表
 * @returns 无
 * 副作用：更新 devices；失败时静默（拦截器已提示）
 */
async function load() {
    loading.value = true;
    try {
        const res = await listDevices({ silentError: true });
        devices.value = res.data?.data ?? [];
    } catch {
        devices.value = [];
    } finally {
        loading.value = false;
    }
}

/**
 * 移除一台设备
 * @param item 待移除设备
 * @returns 无
 * 副作用：移除成功后刷新列表
 * 说明：本机在模板上已禁用点击，后端也会二次校验并拒绝，双重保护
 */
function handleRemove(item: API.UserDeviceVO) {
    // 本机不可移除：兜住可能绕过按钮禁用的调用
    if (item.current || !item.id) {
        message.warning('不能移除当前正在使用的设备');
        return;
    }
    Modal.confirm({
        title: '移除该设备？',
        content: `移除后「${item.deviceName || '未知设备'}」将需要重新登录，确定继续吗？`,
        okText: '移除',
        okType: 'danger',
        cancelText: '取消',
        async onOk() {
            removingId.value = item.id ?? null;
            try {
                await removeDevice({ id: item.id });
                message.success('已移除该设备');
                await load();
            } finally {
                removingId.value = null;
            }
        },
    });
}

onMounted(load);
</script>

<style scoped>
/* 设备面板容器：嵌在个人中心弹窗内，保持与整体玻璃拟态风格一致 */
.device-panel {
    min-height: 120px;
}

/* 空状态提示：居中弱化，不抢视觉焦点 */
.empty {
    padding: 32px 0;
    text-align: center;
    font-size: 13px;
    color: var(--text-muted);
}

/* 单条设备：左右分栏，左侧信息 + 右侧操作 */
.device-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 12px 0;
    border-bottom: 1px solid var(--border-soft);
}

/* 最后一条不画分隔线，避免与弹窗底部重复 */
.device-item:last-child {
    border-bottom: none;
}

/* 左侧信息区：图标 + 文本 */
.device-left {
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
}

/* 设备图标：圆形底，呼应其他入口卡片的图标样式 */
.device-icon {
    width: 36px;
    height: 36px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 50%;
    background: rgba(var(--accent-rgb), 0.12);
    color: var(--accent);
    font-size: 16px;
}

/* 本机头像：覆盖圆形底色，直接贴合头像圆角 */
.device-avatar {
    border-radius: 50%;
}

/* 文本区允许收缩，长 User-Agent 用省略号截断 */
.device-meta {
    min-width: 0;
}

/* 设备名：主信息，允许换行避免撑破弹窗 */
.device-name {
    font-size: 14px;
    font-weight: 500;
    color: var(--text-primary);
    word-break: break-all;
}

/* 「本机」标签：与设备名同一行，弱化显示 */
.device-now {
    margin-left: 6px;
    font-size: 11px;
}

/* 时间行：次要信息 */
.device-time {
    margin-top: 2px;
    font-size: 12px;
    color: var(--text-secondary);
}
</style>
