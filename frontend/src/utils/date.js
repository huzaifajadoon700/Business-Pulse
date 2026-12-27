// Local calendar date as yyyy-mm-dd. toISOString() would give the UTC date,
// which is still yesterday during the first hours of the day east of UTC.
export function toDateInput(date = new Date()) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}
