/**
 * useMarkdownHeading：Markdown 标题操作的纯函数工具
 *
 * 背景：md-editor-v3 自带的 Ctrl/⌘ + 1~6 快捷键与内置「标题」下拉，执行后会把
 * 整行正文选中（选区从「# 」之后开始，覆盖到行尾）。用户接着按回车，回车会替换掉
 * 选区内容，整行标题文字就消失了；直接输入同样会把整行文字覆盖。
 *
 * 这里改为只重写行首的 # 前缀、正文原样保留，并把光标还原到原来的文字位置，
 * 不再产生整行选区。快捷键与自定义标题工具栏共用同一套实现，保证两个入口行为一致。
 */
import type { DOMEventHandlers } from 'md-editor-v3';

/**
 * 编辑器视图类型：从 md-editor-v3 暴露的 domEventHandlers 签名反推得到，
 * 这样不必把 @codemirror/view 直接写进 package.json 也能拿到完整类型。
 */
export type MarkdownEditorView = Parameters<NonNullable<DOMEventHandlers['keydown']>>[1];

/**
 * 行首标题前缀：一到六个 # 后跟至少一个空格/制表符，或整行只有 #。
 * 不带空格的情况（如 `##foo`）在 Markdown 里不是标题，因此不匹配、不剥离。
 */
const HEADING_PREFIX_PATTERN = /^(#{1,6})(?:[ \t]+|$)/;

/** 标题级别合法区间：0 表示正文（清除标题前缀），1~6 对应 h1~h6 */
const MIN_HEADING_LEVEL = 0;
const MAX_HEADING_LEVEL = 6;

/**
 * 拆出行首的标题前缀与正文内容
 * @param lineText 原始行文本
 * @returns prefix 为已存在的标题前缀（无则为空串），content 为去掉前缀后的正文
 */
function splitHeadingPrefix(lineText: string): { prefix: string; content: string } {
    const matched = HEADING_PREFIX_PATTERN.exec(lineText);
    if (!matched) {
        return { prefix: '', content: lineText };
    }
    return { prefix: matched[0], content: lineText.slice(matched[0].length) };
}

/**
 * 把选区覆盖到的每一行统一改成指定级别的标题
 *
 * 只替换行首的 # 前缀，正文原样保留；光标定位规则：
 * - 单光标：保持光标相对正文的偏移，前缀变长/变短都不会把光标甩到行首或行尾
 * - 多行选区：光标落到最后一行的行尾，方便直接回车续写
 *
 * @param view 当前编辑器视图，来自 MdEditor 的 getEditorView()
 * @param level 目标级别，0 表示正文，1~6 表示 h1~h6
 * @returns 是否真正执行了修改，false 表示参数非法或视图不可用
 */
export function applyHeadingLevel(view: MarkdownEditorView | undefined, level: number): boolean {
    if (!view || level < MIN_HEADING_LEVEL || level > MAX_HEADING_LEVEL) {
        return false;
    }

    const { state } = view;
    const { doc } = state;
    const mainRange = state.selection.main;

    // 收集选区涉及的行号并去重，避免多行选区里同一行被重复改写
    const lineNumbers = new Set<number>();
    for (const range of state.selection.ranges) {
        const startLine = doc.lineAt(range.from).number;
        const endLine = doc.lineAt(range.to).number;
        for (let lineNumber = startLine; lineNumber <= endLine; lineNumber += 1) {
            lineNumbers.add(lineNumber);
        }
    }
    if (lineNumbers.size === 0) {
        return false;
    }

    // 目标前缀：正文为空串，标题为「#」乘以级别再加一个空格
    const nextPrefix = level === 0 ? '' : `${'#'.repeat(level)} `;
    const sortedLineNumbers = [...lineNumbers].sort((a, b) => a - b);

    // 单光标场景下，先算出光标相对正文的偏移，改写完成后据此还原位置
    const mainLine = doc.lineAt(mainRange.from);
    const mainLineContentOffset = mainRange.empty
        ? Math.max(0, mainRange.from - mainLine.from - splitHeadingPrefix(mainLine.text).prefix.length)
        : -1;

    const changes: Array<{ from: number; to: number; insert: string }> = [];
    // 累计行长度变化量：把「旧文档坐标」换算成改动后的新坐标，供光标定位使用
    let accumulatedDelta = 0;
    // 兜底光标位置：多行选区时取最后一行的行尾
    let caretPosition = 0;
    for (const lineNumber of sortedLineNumbers) {
        const line = doc.line(lineNumber);
        const { content } = splitHeadingPrefix(line.text);
        const nextText = `${nextPrefix}${content}`;
        changes.push({ from: line.from, to: line.to, insert: nextText });

        const newLineStart = line.from + accumulatedDelta;
        if (lineNumber === mainLine.number && mainLineContentOffset >= 0) {
            // 单光标：落回原文字位置，不超出正文长度，避免光标跑到行尾之外
            caretPosition = newLineStart + nextPrefix.length
                + Math.min(mainLineContentOffset, content.length);
        } else {
            caretPosition = newLineStart + nextText.length;
        }
        accumulatedDelta += nextText.length - line.text.length;
    }

    view.dispatch({
        changes,
        // 关键：落成单光标而不是整行选区，这样回车是换行、输入是接着写
        selection: { anchor: caretPosition },
        scrollIntoView: true,
    });
    view.focus();
    return true;
}

/**
 * 判断键盘事件是否为 Ctrl（macOS 上为 ⌘）+ 1~6 的标题快捷键
 * @param event 编辑器内触发的键盘事件
 * @returns 命中的标题级别，未命中返回 null
 */
export function resolveHeadingLevel(event: KeyboardEvent): number | null {
    // 带 Alt / Shift 的组合键与浏览器或编辑器其它功能重叠，一律不接管
    if (!(event.ctrlKey || event.metaKey) || event.altKey || event.shiftKey) {
        return null;
    }

    // 优先用 event.code 判定数字键，避免中文输入法下 event.key 变成其它字符
    const matched = /^Digit([1-6])$/.exec(event.code) ?? /^([1-6])$/.exec(event.key);
    if (!matched) {
        return null;
    }

    const level = Number(matched[1]);
    return Number.isInteger(level) ? level : null;
}

/** 标题菜单项：级别与中文说明，供自定义标题工具栏渲染 */
export const HEADING_MENU_ITEMS: ReadonlyArray<{ level: number; label: string; desc: string }> = [
    { level: 1, label: 'H1', desc: '一级标题' },
    { level: 2, label: 'H2', desc: '二级标题' },
    { level: 3, label: 'H3', desc: '三级标题' },
    { level: 4, label: 'H4', desc: '四级标题' },
    { level: 5, label: 'H5', desc: '五级标题' },
    { level: 6, label: 'H6', desc: '六级标题' },
];
