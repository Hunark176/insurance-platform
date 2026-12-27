export const formatCurrency = (amount: number) => {
  return amount.toLocaleString('de-DE', {
    style: 'currency',
    currency: 'EUR',
  })
}

/** Calendar date (yyyy-mm-dd) in German notation; dates carry no time zone. */
export const formatDate = (date: string) =>
  new Intl.DateTimeFormat('de-DE', { dateStyle: 'medium', timeZone: 'UTC' }).format(
    new Date(`${date}T00:00:00Z`),
  )

/** Point in time (ISO instant) in German notation and the viewer's time zone. */
export const formatDateTime = (instant: string) =>
  new Intl.DateTimeFormat('de-DE', { dateStyle: 'medium', timeStyle: 'short' }).format(
    new Date(instant),
  )

/** "1 Eintrag", "2 Einträge": picks the singular for exactly one. */
export const countLabel = (count: number, singular: string, plural: string) =>
  `${count} ${count === 1 ? singular : plural}`
