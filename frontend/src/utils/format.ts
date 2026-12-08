/** 金额千分位格式化，固定两位小数。 */
export function formatMoney(value: number | string | null | undefined): string {
  if (value === null || value === undefined || value === '') return '0.00';
  const numeric = Number(value);
  if (Number.isNaN(numeric)) return '0.00';
  return numeric.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });
}

/** 带人民币符号的金额。 */
export function formatCurrency(value: number | string | null | undefined): string {
  return `¥ ${formatMoney(value)}`;
}

/** 卡号脱敏：6222021234567890001 → 6222********0001。 */
export function maskCardNo(cardNo: string | null | undefined): string {
  return maskMiddle(cardNo || '', 4, 4);
}

/** 身份证脱敏：310101199001011234 → 310101********1234。 */
export function maskIdCard(idCard: string | null | undefined): string {
  return maskMiddle(idCard || '', 6, 4);
}

/** 手机号脱敏：13800138000 → 138****8000。 */
export function maskPhone(phone: string | null | undefined): string {
  return maskMiddle(phone || '', 3, 4);
}

function maskMiddle(value: string, prefixKeep: number, suffixKeep: number): string {
  if (!value || value.length <= prefixKeep + suffixKeep) return value;
  const stars = '*'.repeat(value.length - prefixKeep - suffixKeep);
  return `${value.slice(0, prefixKeep)}${stars}${value.slice(value.length - suffixKeep)}`;
}

/** 时间展示：取 yyyy-MM-dd HH:mm。 */
export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-';
  if (value.length >= 16) return value.slice(0, 16);
  return value;
}

/** 日期展示：取 yyyy-MM-dd。 */
export function formatDate(value: string | null | undefined): string {
  if (!value) return '-';
  if (value.length >= 10) return value.slice(0, 10);
  return value;
}

/** 年化利率展示：6.00 → 6.00%。 */
export function formatRate(value: number | string | null | undefined): string {
  if (value === null || value === undefined || value === '') return '-';
  return `${Number(value).toFixed(2)}%`;
}
