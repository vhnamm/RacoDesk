export const WEEK_DAYS = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN']
// dayjs().day(): 0 = Sunday ... 6 = Saturday
export const DAY_TO_DAYJS = { T2: 1, T3: 2, T4: 3, T5: 4, T6: 5, T7: 6, CN: 0 }
export const TIME_SLOTS = [
  { value: '18:30-20:30', label: '18:30 - 20:30', start: '18:30', end: '20:30' },
  { value: '19:00-21:00', label: '19:00 - 21:00', start: '19:00', end: '21:00' },
  { value: '08:30-11:30', label: '08:30 - 11:30', start: '08:30', end: '11:30' },
]
