export function formatValue(value: unknown): string {
  return value === null || value === undefined || value === ""
    ? "---"
    : String(value);
}

export const indexDisplay = (
  pageNo?: number,
  pageSize?: number,
  index?: number,
) => {
  return ((pageNo || 1) - 1) * (pageSize || 10) + (index || 1);
};
