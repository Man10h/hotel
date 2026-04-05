export function formatCurrency(value: number): string {
  return `${value.toLocaleString()} VND`;
}

export function toInputDate(isoDate: string): string {
  if (!isoDate) return "";
  return isoDate.slice(0, 10);
}
