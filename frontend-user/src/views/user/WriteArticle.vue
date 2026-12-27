<template>
    <div class="write-article">
        <PageHeader :title="isEdit ? '编辑文章' : '写文章'">
            保存草稿随时改，提交后由管理员审核，通过后将在首页与归档展示
        </PageHeader>

        <!-- 驳回提示条（仅编辑被驳回的草稿时出现） -->
        <div v-if="rejectReason" class="reject-banner glass-card">
            <ExclamationCircleOutlined />
            <div>
                <div class="reject-title">上次被驳回</div>
                <div class="reject-text">原因：{{ rejectReason }}</div>
            </div>
        </div>

        <!-- 标题 -->
        <div class="panel glass-card title-panel">
            <a-input v-model:value="form.title" placeholder="请输入文章标题..." class="title-input" :bordered="false"
                :maxlength="80" />
        </div>

        <div class="editor-layout">
            <!-- Markdown 编辑器：keydown 捕获阶段接管标题快捷键，避免内置逻辑选中整行 -->
            <div class="editor-wrap panel glass-card" @keydown.capture="onEditorKeydown">
                <MdEditor ref="editorRef" v-model="form.content" :theme="'dark'" preview-theme="vuepress" language="zh-CN"
                    :toolbars="editorToolbars" input-box-width="55%" :on-upload-img="onUploadImg" class="md-editor">
                    <!-- 自定义标题工具栏：替代内置 title 下拉，执行后只保留光标，不再整行选中 -->
                    <template #defToolbars>
                        <MarkdownHeadingToolbar @select="onHeadingSelect" />
                    </template>
                </MdEditor>
            </div>

            <!-- 右侧设置面板 -->
            <div class="settings-panel">
                <div class="panel glass-card setting-card">
                    <div class="setting-label">封面图</div>
                    <div class="cover-preview-wrap" @click="triggerCoverUpload">
                        <img v-if="form.coverUrl" :src="form.coverUrl" class="cover-preview" alt="封面" />
                        <div v-else class="cover-placeholder">
                            <LoadingOutlined v-if="coverUploading" />
                            <PictureOutlined v-else />
                            <span>点击上传</span>
                        </div>
                        <div v-if="form.coverUrl" class="cover-mask">
                            <CameraOutlined />
                            <span>更换</span>
                        </div>
                    </div>
                    <input ref="coverInputRef" type="file" accept="image/png,image/jpeg,image/jpg,image/webp"
                        style="display:none" @change="onCoverChange" />
                </div>

                <div class="panel glass-card setting-card">
                    <div class="setting-label">摘要</div>
                    <a-textarea v-model:value="form.summary" placeholder="一句话简介（可选）"
                        :auto-size="{ minRows: 2, maxRows: 4 }" :maxlength="200" show-count />
                </div>

                <div class="panel glass-card setting-card">
                    <div class="setting-label">分类</div>
                    <a-select v-model:value="form.categoryId" placeholder="选择分类" allow-clear style="width:100%"
                        :options="categoryOptions.map(c => ({ value: c.id, label: c.categoryName }))" />
                </div>

                <div class="panel glass-card setting-card">
                    <div class="setting-label">标签</div>
                    <a-select v-model:value="form.tagIds" mode="multiple" placeholder="选择标签" allow-clear
                        style="width:100%" :options="tagOptions.map(t => ({ value: t.id, label: t.tagName }))" />
                </div>

                <div class="panel glass-card setting-card action-card">
                    <a-button block @click="save(0)" :loading="saving">
                        <SaveOutlined />保存草稿
                    </a-button>
                    <a-button block type="primary" :loading="saving" style="margin-top:10px" @click="save(1)">
                        <SendOutlined />{{ isEdit && originalStatus === 1 ? '重新提交审核' : '提交审核' }}
                    </a-button>
                    <p class="action-hint">提交后管理员将进行审核，<br />通过后即在前台展示。</p>
                </div>
            </div>
        </div>
    </div>
</template>

<!--
  WriteArticle：前台「写文章 / 编辑文章」
  - 同一页面通过 query.id 区分新建/编辑
  - 已发布的文章不允许前台再编辑（直接跳走）
  - 「保存草稿」与「提交审核」共用同一接口，仅 status 不同（0 / 1）
  - 封面、正文图片均走文件上传接口，封面后端会返回 thumbnailUrl
  - 标题操作（快捷键与工具栏下拉）统一走 useMarkdownHeading，只改行首 # 前缀，
    避免 md-editor-v3 内置实现执行后整行被选中，导致回车/输入把标题正文冲掉
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { message } from 'ant-design-vue';
import { MdEditor } from 'md-editor-v3';
import type { ExposeParam, ToolbarNames } from 'md-editor-v3';
import 'md-editor-v3/lib/style.css';
import {
    PictureOutlined,
    CameraOutlined,
    LoadingOutlined,
    SaveOutlined,
    SendOutlined,
    ExclamationCircleOutlined,
} from '@ant-design/icons-vue';
import {
    getArticle,
    submitMyArticle,
    updateMyArticle,
} from '@/api/articleController';
import { listCategoryByPageVo } from '@/api/categoryController';
import { listTagByPageVo } from '@/api/tagController';
import { uploadFile } from '@/api/fileController';
import PageHeader from '@/components/PageHeader.vue';
import MarkdownHeadingToolbar from '@/components/MarkdownHeadingToolbar.vue';
import { applyHeadingLevel, resolveHeadingLevel } from '@/composables/useMarkdownHeading';


const route = useRoute();
const router = useRouter();

const articleId = ref<string | undefined>(
    typeof route.query.id === 'string' && route.query.id ? route.query.id : undefined,
);
const isEdit = computed(() => articleId.value !== undefined);
const originalStatus = ref<number | undefined>(undefined);
const rejectReason = ref<string>('');

interface WriteForm {
    title: string;
    content: string;
    summary: string;
    coverUrl: string;
    categoryId?: number;
    tagIds: number[];
}

const form = reactive<WriteForm>({
    title: '',
    content: '',
    summary: '',
    coverUrl: '',
    categoryId: undefined,
    tagIds: [],
});

const categoryOptions = ref<Array<{ id: number; categoryName: string }>>([]);
const tagOptions = ref<Array<{ id: number; tagName: string }>>([]);

const saving = ref(false);

/* 编辑器实例：用于取 CodeMirror 视图，执行标题改写与光标定位 */
const editorRef = ref<ExposeParam | null>(null);

/**
 * 工具栏排布：保留全部写作类工具（含上下标、mermaid、katex），
 * 只去掉与写作无关、或在本站重复/不可用的项：
 * - save：右栏已有「保存草稿 / 提交审核」，避免两个保存入口
 * - prettier：依赖 CDN 上的 prettier，未配置时点了只会报错
 * - pageFullscreen：与 fullscreen 功能重叠，保留后者
 * - htmlPreview / catalog / github：本站用不到，占位却把工具栏挤到溢出
 * - preview：单栏实时渲染模式下预览已在正文内联呈现，双栏预览按钮失去意义，
 *   留着会让用户误以为要切回双栏，因此一并去掉，只保留 fullscreen
 * 下标 0 用来挂载自定义标题下拉（对应 #defToolbars 插槽里的第一个节点），
 * 位置沿用内置 title 的位置，用户肌肉记忆不变。
 */
const editorToolbars: ToolbarNames[] = [
    'bold',
    'underline',
    'italic',
    'strikeThrough',
    '-',
    0,
    'sub',
    'sup',
    'quote',
    'unorderedList',
    'orderedList',
    'task',
    '-',
    'codeRow',
    'code',
    'link',
    'image',
    'table',
    'mermaid',
    'katex',
    '-',
    'revoke',
    'next',
    '=',
    'fullscreen',
];

// 编辑态需要先把已有内容回填到 form；新建态只拉分类/标签下拉
onMounted(async () => {
    const [catRes, tagRes] = await Promise.all([
        listCategoryByPageVo({ current: 1, pageSize: 200 }, { silentError: true }),
        listTagByPageVo({ current: 1, pageSize: 200 }, { silentError: true }),
    ]);
    categoryOptions.value = (catRes.data?.data?.records ?? []) as Array<{ id: number; categoryName: string }>;
    tagOptions.value = (tagRes.data?.data?.records ?? []) as Array<{ id: number; tagName: string }>;

    if (articleId.value) {
        try {
            const res = await getArticle({ id: articleId.value as unknown as number });
            const vo = res.data?.data;
            if (vo) {
                if (vo.status === 2) {
                    message.warning('已发布的文章不可在前台直接编辑');
                    router.replace('/user/articles');
                    return;
                }
                form.title = vo.title ?? '';
                form.content = vo.content ?? '';
                form.summary = vo.summary ?? '';
                form.coverUrl = vo.coverUrl ?? '';
                form.categoryId = vo.categoryId ?? undefined;
                form.tagIds = ((vo.tags ?? []) as Array<{ id: number }>).map((t) => t.id);
                originalStatus.value = vo.status;
                rejectReason.value = vo.rejectReason ?? '';
            }
        } catch {
            message.error('加载文章失败');
        }
    }
});

// ---------- 标题操作 ----------
/**
 * 编辑器 keydown 捕获处理：命中 Ctrl/⌘ + 1~6 时先拦截事件，再走自定义标题逻辑。
 * 捕获阶段先于 CodeMirror 自身的 keymap 执行，stopPropagation 可确保内置
 * 「整行替换并选中」的实现不再触发。
 * 只有拿到编辑器视图时才拦截：否则放行，避免按键被无声吞掉。
 * @param event 编辑器容器内冒泡上来的键盘事件
 */
function onEditorKeydown(event: KeyboardEvent) {
    const level = resolveHeadingLevel(event);
    if (level === null) {
        return;
    }
    const view = editorRef.value?.getEditorView();
    if (!view) {
        return;
    }
    event.preventDefault();
    event.stopPropagation();
    applyHeadingLevel(view, level);
}

/**
 * 自定义标题下拉的回调：把菜单选中的级别交给统一实现。
 * level 为 0 表示清除标题前缀、还原成正文段落。
 * @param level 标题级别 0~6
 */
function onHeadingSelect(level: number) {
    applyHeadingLevel(editorRef.value?.getEditorView(), level);
}

// ---------- 封面上传 ----------
const coverInputRef = ref<HTMLInputElement | null>(null);
const coverUploading = ref(false);

function triggerCoverUpload() {
    coverInputRef.value?.click();
}

// 上传封面：优先使用后端生成的缩略图地址（thumbnailUrl），节省列表页图片流量
async function onCoverChange(e: Event) {
    const file = (e.target as HTMLInputElement).files?.[0];
    if (!file) return;
    if (file.size > 5 * 1024 * 1024) {
        message.error('图片不能超过 5MB');
        return;
    }
    coverUploading.value = true;
    try {
        const res = await uploadFile({ type: 'cover' }, {}, file);
        const result = res.data?.data;
        const url = result?.thumbnailUrl ?? result?.url;
        if (url) {
            form.coverUrl = url;
            message.success('封面上传成功');
        }
    } finally {
        coverUploading.value = false;
        // 清空 input 值，否则同一文件不会再次触发 change
        if (coverInputRef.value) coverInputRef.value.value = '';
    }
}

async function onUploadImg(files: File[], callback: (urls: string[]) => void) {
    const urls: string[] = [];
    for (const file of files) {
        try {
            const res = await uploadFile({ type: 'content' }, {}, file);
            const url = res.data?.data?.url;
            if (url) urls.push(url);
        } catch {
            urls.push('');
        }
    }
    callback(urls);
}

// ---------- 保存 / 提交 ----------
// targetStatus: 0=草稿（无字段校验，标题可空），1=提交审核（强制标题+正文非空）
async function save(targetStatus: 0 | 1) {
    if (targetStatus === 1) {
        if (!form.title.trim()) {
            message.warning('请输入文章标题');
            return;
        }
        if (!form.content.trim()) {
            message.warning('请输入文章内容');
            return;
        }
    }
    saving.value = true;
    try {
        if (isEdit.value && articleId.value) {
            const res = await updateMyArticle({
                id: articleId.value as unknown as number,
                title: form.title,
                summary: form.summary,
                content: form.content,
                coverUrl: form.coverUrl,
                categoryId: form.categoryId,
                tagIds: form.tagIds,
                status: targetStatus,
            });
            if (res.data?.data) {
                message.success(targetStatus === 1 ? '已提交，等待审核' : '草稿已保存');
                router.push('/user/articles');
            }
        } else {
            const res = await submitMyArticle({
                title: form.title,
                summary: form.summary,
                content: form.content,
                coverUrl: form.coverUrl,
                categoryId: form.categoryId,
                tagIds: form.tagIds,
                status: targetStatus,
            });
            if (res.data?.data) {
                message.success(targetStatus === 1 ? '已提交，等待审核' : '草稿已保存');
                router.push('/user/articles');
            }
        }
    } finally {
        saving.value = false;
    }
}
</script>

<style scoped>
/* 页面根容器：纵向排列标题、驳回条、标题输入与编辑区，统一控制段间距 */
.write-article {
    display: flex;
    flex-direction: column;
    gap: 14px;
}

/* PageHeader 内的 h1：写作页作为主任务页，标题字号比通用页头略大 */
:deep(.page-head h1) {
    font-size: 26px;
    font-weight: 700;
    margin-bottom: 6px;
}

/* 驳回提示条：红色描边卡片，仅在编辑被驳回的草稿时渲染 */
.reject-banner {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 14px 20px;
    border: 1px solid rgba(239, 68, 68, 0.32);
    color: #fca5a5;
}

/* 驳回条左侧的警告图标：放大一档，让提示更容易被看到 */
.reject-banner :deep(.anticon) {
    font-size: 22px;
}

/* 驳回条的标题行：加粗，与下方原因文本形成层次 */
.reject-title {
    font-weight: 600;
    margin-bottom: 2px;
}

/* 驳回原因正文：次要色，避免红色高亮区整体过亮 */
.reject-text {
    font-size: 13px;
    color: rgba(245, 243, 255, 0.7);
}

/* 通用卡片内边距：写作页所有玻璃卡片共用的基准内边距 */
.panel {
    padding: 14px 18px;
}

/* 标题输入卡片：上下内边距压薄，让大字号标题更贴近卡片视觉中心 */
.title-panel {
    padding: 8px 18px;
}

/* 标题输入框本体：去掉 antd 默认背景与边框，融进卡片形成「无框大标题」观感 */
.title-input {
    background: transparent !important;
    border: none !important;
}

/* 标题输入框内部 input：接管字号与字重，做成页面级大标题 */
:deep(.title-input input) {
    background: transparent !important;
    font-size: 22px;
    font-weight: 700;
    color: var(--text-primary) !important;
}

/* 编辑区主布局：编辑器占满剩余宽度，设置栏固定 260px 且顶部对齐。
   用 grid 代替 flex，宽度分配更稳定；设置栏作为辅助信息固定在右侧，
   不参与写作视线的横向移动。
   注：编辑器内部是「源码 + 预览」双栏，需要足够横向空间，
   因此写作页在 BasicLayout 里启用了 1280px 宽屏画布（见 .blog-content-wide） */
.editor-layout {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 260px;
    gap: 16px;
    align-items: start;
}

/* 编辑器外壳：去掉内边距让工具栏贴边，同时兜住圆角避免内容溢出 */
.editor-wrap {
    min-width: 0;
    padding: 0;
    overflow: hidden;
}

/* 编辑器高度：跟随视口自适应，下限定在 520px 保证短屏也有足够书写空间，
   上限 900px 避免超高屏拉出大片空白编辑区 */
.md-editor {
    height: clamp(520px, calc(100vh - 240px), 900px);
    border-radius: var(--radius-card);
}

/* 设置栏：吸附在顶栏下方随页滚动；内容超出视口时内部滚动，避免底部按钮被裁掉。
   max-height 里额外扣掉 96px：右下角悬浮播放器（高 72 + 底部 24）会盖住右栏底部，
   预留这段空间后「保存草稿 / 提交审核」不会被播放器压住 */
.settings-panel {
    position: sticky;
    top: 84px;
    max-height: calc(100vh - 200px);
    overflow-y: auto;
    overscroll-behavior: contain;
    display: flex;
    flex-direction: column;
    gap: 12px;
    align-self: start;
}

/* 单个设置卡：收紧内边距，让右栏整体视觉重量与编辑器接近 */
.setting-card {
    padding: 12px 16px;
}

/* 设置卡的小标题（封面图 / 摘要 / 分类 / 标签）：小号大写字，作为分组标识 */
.setting-label {
    font-size: 12px;
    font-weight: 600;
    color: var(--text-secondary);
    letter-spacing: 0.06em;
    text-transform: uppercase;
    margin-bottom: 10px;
}

/* 封面上传区：占位高度压缩一档，留出更多纵向空间给分类/标签 */
.cover-preview-wrap {
    position: relative;
    width: 100%;
    height: 104px;
    border-radius: 10px;
    overflow: hidden;
    cursor: pointer;
    background: rgba(255, 255, 255, 0.04);
    border: 1.5px dashed var(--border-soft);
    display: flex;
    align-items: center;
    justify-content: center;
}

/* 封面缩略图：填满上传区并按 16:9 左右裁切，不拉伸变形 */
.cover-preview {
    width: 100%;
    height: 100%;
    object-fit: cover;
}

/* 封面空态容器：居中摆放图标与「点击上传」文案 */
.cover-placeholder {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    color: var(--text-muted);
    font-size: 22px;
}

/* 封面空态文案：比图标小一档，形成主次 */
.cover-placeholder span {
    font-size: 12px;
}

/* 封面悬浮遮罩：默认透明，鼠标移入时显现「更换」提示 */
.cover-mask {
    position: absolute;
    inset: 0;
    background: rgba(0, 0, 0, 0.45);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
    opacity: 0;
    transition: opacity 0.2s;
    color: #fff;
    font-size: 20px;
}

/* 遮罩内「更换」文案：与图标形成主次 */
.cover-mask span {
    font-size: 12px;
}

/* 悬浮到封面区时显现遮罩，提示可点击更换封面 */
.cover-preview-wrap:hover .cover-mask {
    opacity: 1;
}

/* 底部操作卡：按钮与提示文案居中 */
.action-card {
    text-align: center;
}

/* 操作卡的补充提示：最小字号，避免抢过两个主按钮 */
.action-hint {
    margin-top: 12px;
    font-size: 11px;
    color: var(--text-muted);
    line-height: 1.6;
}

/* 摘要等多行 textarea 局部覆写圆角（不动 App.vue 全局规则） */
.settings-panel :deep(textarea.ant-input) {
    border-radius: var(--radius-sm) !important;
    padding: 10px 12px !important;
    line-height: 1.6;
    resize: vertical;
}

/* 摘要的字数统计：弱化配色与字号，避免和输入内容争视觉焦点 */
.settings-panel :deep(.ant-input-textarea-show-count::after) {
    color: var(--text-muted);
    font-size: 11px;
}

/* ---------- 编辑器工具栏：避免末位图标被裁切 ---------- */
/* md-editor 原生是 overflow-x:auto + scrollbar-width:none（隐藏滚动条），
   工具项一多，末尾按钮会被裁在可视区外且看不出可滚动，观感就是「被遮住」。
   这里改为允许换行，让所有按钮始终完整可见；左右同轴都设 visible，
   否则按规范 visible 会被强制算成 auto，仍然留下不可见的横滚区域 */
.md-editor :deep(.md-editor-toolbar-wrapper) {
    overflow: visible;
    padding: 6px 8px;
}

/* 工具栏本体允许换行，并显式铺满宽度，右侧分组空间不足时整体换到下一行 */
.md-editor :deep(.md-editor-toolbar) {
    flex-wrap: wrap;
    row-gap: 4px;
    box-sizing: border-box;
    width: 100%;
}

/* 左侧分组自身也允许换行，窄屏时不会把中间按钮挤出可视区 */
.md-editor :deep(.md-editor-toolbar-left) {
    flex-wrap: wrap;
    min-width: 0;
}

/* 右侧分组换行后仍靠右对齐：auto 外边距在独占一行的 flex 行里同样生效 */
.md-editor :deep(.md-editor-toolbar-right) {
    flex-wrap: wrap;
    margin-inline-start: auto;
}

/* ≤1200：右栏再收窄一档、间距收紧，优先保住正文书写宽度 */
@media (max-width: 1200px) {
    /* 双列布局：右栏从 260px 收到 240px，把省下的宽度让给编辑器 */
    .editor-layout {
        grid-template-columns: minmax(0, 1fr) 240px;
        gap: 12px;
    }

    /* 所有卡片：同步收紧内边距，配合更窄的右栏 */
    .panel {
        padding: 12px 14px;
    }
}

/* ≤960：编辑器与右栏改为上下堆叠，4 张设置卡 2×2 排列 */
@media (max-width: 960px) {
    /* 布局改为单列，编辑器占满整行 */
    .editor-layout {
        grid-template-columns: minmax(0, 1fr);
        gap: 12px;
    }

    /* 设置栏：取消吸顶与内部滚动，改为两列网格平铺在编辑器下方。
       max-height / overflow-y 一并复位，否则网格仍会被限高并出现内部滚动条 */
    .settings-panel {
        position: static;
        max-height: none;
        overflow-y: visible;
        display: grid;
        grid-template-columns: repeat(2, 1fr);
        gap: 10px;
    }

    /* 底部操作卡：跨满两列，保证两个主按钮有足够宽度 */
    .settings-panel .action-card {
        grid-column: 1 / -1;
    }

    /* 编辑器：改用视口高度的百分比，窄屏下同样保持足够的书写区域 */
    .md-editor {
        height: 60vh;
        min-height: 420px;
    }
}

/* ≤768：标题与按钮收窄 */
@media (max-width: 768px) {
    /* 页头主标题：平板竖屏下调小，避免标题换行 */
    :deep(.page-head h1) {
        font-size: 22px;
    }

    /* 页头副标题：同步收小，与主标题保持比例 */
    :deep(.page-head .subtitle) {
        font-size: 12px;
    }

    /* 页面根容器：缩小段间距，节省纵向空间 */
    .write-article {
        gap: 10px;
    }

    /* 所有卡片：移动端统一内边距 */
    .panel {
        padding: 12px;
    }

    /* 标题输入框：输入文字缩小，避免在小屏被截断 */
    :deep(.title-input input) {
        font-size: 18px !important;
    }

    /* 编辑器：再压低高度下限，给移动端虚拟键盘留出空间 */
    .md-editor {
        height: 55vh;
        min-height: 360px;
    }

    /* 驳回提示条：缩小内边距与图标间距 */
    .reject-banner {
        padding: 12px 14px;
        gap: 10px;
    }
}

/* ≤480：单列布局 */
@media (max-width: 480px) {
    /* 设置栏：两列改为单列，每张卡独占一行 */
    .settings-panel {
        grid-template-columns: 1fr;
    }

    /* 封面上传区：进一步压低高度，减少首屏占用 */
    .cover-preview-wrap {
        height: 96px;
    }

    /* 编辑器：最窄屏下限定 320px，保证仍有一屏可见的书写区 */
    .md-editor {
        height: 50vh;
        min-height: 320px;
    }

    /* 页头主标题：手机竖屏最小字号 */
    :deep(.page-head h1) {
        font-size: 20px;
    }

    /* 标题输入框：手机端最小字号，避免超出输入框 */
    :deep(.title-input input) {
        font-size: 16px !important;
    }

    /* 操作卡提示文案：最小字号，尽量不占用纵向空间 */
    .action-hint {
        font-size: 10px;
    }
}
</style>
