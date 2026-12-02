// useDateFormat：前台日期格式化通用 hook
// 抽出来是因为后端时间字段均为 ISO 字符串，多处需要统一展示样式
import dayjs from 'dayjs';
import relativeTime from 'dayjs/plugin/relativeTime';
import 'dayjs/locale/zh-cn';

// 注册相对时间插件并切换中文，「3 分钟前」这类文案才能正常输出
dayjs.extend(relativeTime);
dayjs.locale('zh-cn');

export function useDateFormat() {
  /**
   * 按指定模板格式化时间
   * 输入：时间值 + 模板
   * 输出：格式化后的字符串；空值返回空串
   * 说明：直接交给 dayjs 解析，不要手动 replace 短横线，
   *       否则会破坏 ISO 字符串里的时区符号（如 +00:00 前的 - 不会被误伤，
   *       但形如 2026-12-02T08:13:24.000+00:00 整体会被替换成非法格式）
   */
  function formatDate(d?: string | number | null, pattern = 'YYYY-MM-DD HH:mm') {
    if (!d) {
      return '';
    }
    const parsed = dayjs(d);
    return parsed.isValid() ? parsed.format(pattern) : '';
  }

  function formatDateOnly(d?: string | number | null) {
    return formatDate(d, 'YYYY-MM-DD');
  }

  /**
   * 输出相对时间描述
   * 输入：时间值
   * 输出：形如「刚刚」「3 分钟前」「2 天前」；无法解析时返回空串
   */
  function formatFromNow(d?: string | number | null) {
    if (!d) {
      return '';
    }
    const parsed = dayjs(d);
    return parsed.isValid() ? parsed.fromNow() : '';
  }

  return { formatDate, formatDateOnly, formatFromNow };
}
