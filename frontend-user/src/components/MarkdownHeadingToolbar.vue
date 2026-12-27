<template>
    <a-dropdown :trigger="['click']" placement="bottomLeft" :disabled="disabled">
        <button type="button" class="heading-bar-btn" :class="{ 'heading-bar-btn-disabled': disabled }" title="标题">
            <span class="heading-bar-glyph">H</span>
            <DownOutlined class="heading-bar-arrow" />
        </button>
        <template #overlay>
            <a-menu @click="onMenuClick">
                <a-menu-item v-for="item in HEADING_MENU_ITEMS" :key="String(item.level)">
                    <span class="heading-menu-entry">
                        <span class="heading-menu-badge">{{ item.label }}</span>
                        <span class="heading-menu-text">{{ item.desc }}</span>
                    </span>
                </a-menu-item>
                <a-menu-divider />
                <a-menu-item key="0">
                    <span class="heading-menu-entry">
                        <span class="heading-menu-badge">¶</span>
                        <span class="heading-menu-text">正文段落</span>
                    </span>
                </a-menu-item>
            </a-menu>
        </template>
    </a-dropdown>
</template>

<!--
  MarkdownHeadingToolbar：md-editor-v3 工具栏里的「标题」下拉
  - 通过 #defToolbars 插槽挂进编辑器工具栏，替代内置 title 下拉
  - 内置下拉执行后会把整行正文选中，导致回车/输入冲掉标题文字；
    这里只抛级别，由父组件统一调用 useMarkdownHeading 改写行首前缀
  - theme/previewTheme/language/codeTheme/showToolbarName/disabled/insert 是 md-editor
    克隆自定义工具栏节点时注入的 props，显式声明后不会被当作属性渲染到 DOM 上
-->
<script setup lang="ts">
import { DownOutlined } from '@ant-design/icons-vue';
import { HEADING_MENU_ITEMS } from '@/composables/useMarkdownHeading';

defineProps<{
    theme?: string;
    previewTheme?: string;
    language?: string;
    codeTheme?: string;
    showToolbarName?: boolean;
    disabled?: boolean;
    /** md-editor 注入的插入方法，本组件不使用，仅用于吞掉该属性 */
    insert?: (...args: unknown[]) => void;
}>();

const emit = defineEmits<{
    /** 用户选中标题级别：0 表示正文，1~6 表示 h1~h6 */
    (event: 'select', level: number): void;
}>();

/**
 * 菜单点击：把 antd 的字符串 key 转成标题级别后向上抛出
 * @param info antd 菜单点击回调，key 为字符串形式的标题级别
 */
function onMenuClick(info: { key: string | number }) {
    const level = Number(info.key);
    if (!Number.isInteger(level)) {
        return;
    }
    emit('select', level);
}
</script>

<style scoped>
/* 标题工具栏按钮：横向排布字形与箭头，尺寸对齐 md-editor 的其它工具按钮 */
.heading-bar-btn {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    height: 24px;
    margin: 0 2px;
    padding: 0 6px;
    border: none;
    border-radius: 3px;
    background: transparent;
    color: var(--md-color, #999);
    cursor: pointer;
    transition: background-color 0.2s;
}

/* 按钮悬浮反馈，与 md-editor 内置工具按钮使用同一底色变量 */
.heading-bar-btn:hover {
    background-color: var(--md-bk-color-outstand, rgba(255, 255, 255, 0.12));
}

/* 禁用态：降低不透明度并取消指针反馈 */
.heading-bar-btn-disabled {
    opacity: 0.5;
    cursor: not-allowed;
}

/* 主字形 H：与工具栏图标保持同一视觉重量 */
.heading-bar-glyph {
    font-size: 14px;
    font-weight: 700;
    line-height: 1;
}

/* 下拉箭头：缩小并降低对比，避免和主字形抢视觉焦点 */
.heading-bar-arrow {
    font-size: 9px;
    opacity: 0.6;
}

/* 菜单项内部容器：自己控制横向排版，不依赖 antd 菜单项的 display 实现 */
.heading-menu-entry {
    display: inline-flex;
    align-items: center;
    gap: 10px;
}

/* 级别徽标（H1~H6 / ¶）：定宽让所有说明文字左边缘对齐 */
.heading-menu-badge {
    display: inline-block;
    min-width: 26px;
    font-weight: 700;
    color: var(--accent);
    text-align: left;
}

/* 级别说明文字：次要色，避免整个下拉菜单过亮 */
.heading-menu-text {
    color: var(--text-secondary);
    font-size: 13px;
}
</style>
