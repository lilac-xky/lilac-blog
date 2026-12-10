<template>
    <div class="blog-shell">
        <!-- 全局星空背景 -->
        <StarrySky />

        <!-- 主站全局点击水波层 -->
        <ClickRipple />

        <!-- 顶部导航栏 -->
        <BlogHeader />

        <!-- 主内容区：写作页启用宽屏画布，其它页面保持原有阅读宽度 -->
        <main class="blog-content" :class="{ 'blog-content-wide': isWidePage }">
            <router-view />
        </main>

        <!-- 页脚 -->
        <BlogFooter />

        <!-- 系统公告弹窗：游客与登录用户都会弹，已读后不再弹 -->
        <AnnouncementPopup />

        <!-- 首页使用完整播放器，其余主站页面使用悬浮播放器 -->
        <FloatingMusicPlayer v-if="!isHome" />
    </div>
</template>

<!--
  BasicLayout：前台主布局壳
  星空背景 + 顶部 Header + 主内容 + 页脚，router-view 渲染各页面。
  Header/Footer 单独拆出便于其它无 Header 场景（如登录页）单独引用。
  AnnouncementPopup 挂在布局层，主站任意页面首次进入都会统一触发公告弹窗。
-->
<script setup lang="ts">
import { computed, provide } from 'vue';
import { useRoute } from 'vue-router';
import StarrySky from '@/components/StarrySky.vue';
import ClickRipple from '@/components/ClickRipple.vue';
import FloatingMusicPlayer from '@/components/FloatingMusicPlayer.vue';
import AnnouncementPopup from '@/components/AnnouncementPopup.vue';
import { FakePlayerKey, useFakePlayer } from '@/composables/useFakePlayer';
import { useValidateSession } from '@/composables/useValidateSession';
import BlogHeader from './BlogHeader.vue';
import BlogFooter from './BlogFooter.vue';

const route = useRoute();
const isHome = computed(() => route.name === 'home');

// 宽屏页面白名单：写作/编辑页需要更大的横向画布承载「编辑器 + 设置栏」双列，
// 其余阅读型页面继续沿用 1100px 的舒适行宽，避免正文被拉得过宽。
const WIDE_PAGE_NAMES = ['write-article'];
const isWidePage = computed(() => WIDE_PAGE_NAMES.includes(String(route.name ?? '')));

// 播放器与 BasicLayout 同生命周期：主站内切页不断播，离开主站时自动销毁。
provide(FakePlayerKey, useFakePlayer());

// 进入主站时静默校验一次登录态：token 已被后端清除则顺手清掉本地缓存
useValidateSession();
</script>

<style scoped>
/* 站点外壳：纵向三段式（顶栏 / 内容 / 页脚），保证短内容页页脚也贴底 */
.blog-shell {
    position: relative;
    min-height: 100vh;
    display: flex;
    flex-direction: column;
    z-index: 1;
}

/* 主内容区：居中限宽 + 上下留白，是全站页面统一的内容容器 */
.blog-content {
    position: relative;
    flex: 1;
    width: 100%;
    max-width: 1100px;
    margin: 0 auto;
    padding: 36px 28px 60px;
}

/* 宽屏变体：仅写作页启用，宽度与顶栏 1280px 对齐、左右内边距也和顶栏一致，
   让「标题栏 / 编辑器 / 设置栏」与站点导航处在同一条视觉基准线上。
   选择器优先级与 .blog-content 相同，靠后声明覆盖 max-width 与内边距。 */
.blog-content-wide {
    max-width: 1280px;
    padding: 32px 32px 40px;
}

@media (max-width: 720px) {
    /* 窄屏内容区：左右内边距收窄到 16px，为正文让出更多可用宽度 */
    .blog-content {
        padding: 24px 16px 48px;
    }
}
</style>
