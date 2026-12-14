import { useMemo, useState } from 'react'
import useDebounce from './useDebounce'

const EMPTY = { keyword: '', language: undefined, level: undefined, duration: undefined, feeFrom: null, feeTo: null }

const normalize = (s) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').toLowerCase()

/** Client-side catalog filtering. `applyKeyword()` skips the debounce (Search button). */
export default function useCourseFilter(courses) {
  const [filters, setFilters] = useState(EMPTY)
  const [forcedKeyword, setForcedKeyword] = useState(null)
  const debouncedKeyword = useDebounce(filters.keyword, 300)
  const keyword = forcedKeyword ?? debouncedKeyword

  const setFilter = (patch) => {
    setForcedKeyword(null)
    setFilters((prev) => ({ ...prev, ...patch }))
  }
  const applyKeyword = () => setForcedKeyword(filters.keyword)
  const reset = () => {
    setForcedKeyword(null)
    setFilters(EMPTY)
  }

  const result = useMemo(() => {
    const k = normalize(keyword.trim())
    return courses.filter((c) => {
      if (k && !normalize(c.name).includes(k) && !normalize(c.code).includes(k)) return false
      if (filters.language && c.language !== filters.language) return false
      if (filters.level && c.level !== filters.level) return false
      if (filters.duration && c.durationMonths !== filters.duration) return false
      if (filters.feeFrom != null && c.fee < filters.feeFrom) return false
      if (filters.feeTo != null && c.fee > filters.feeTo) return false
      return true
    })
  }, [courses, keyword, filters])

  const isFiltering = Object.values(filters).some((v) => v !== '' && v != null)
  return { filters, setFilter, applyKeyword, reset, result, isFiltering }
}
