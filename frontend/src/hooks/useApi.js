import { useCallback, useEffect, useState } from 'react'

/**
 * Gọi API khi trang mở và mỗi khi `deps` đổi. Trả về { data, error, loading, reload }.
 * Dữ liệu cũ vẫn hiện trong lúc tải lại (loading = true) nên bảng không bị nháy.
 */
export default function useApi(fn, deps = []) {
  const [tick, setTick] = useState(0)
  const key = JSON.stringify([...deps, tick])
  const [state, setState] = useState({ key: null, data: null, error: null })

  useEffect(() => {
    let off = false
    fn().then(
      (data) => !off && setState({ key, data, error: null }),
      (error) => !off && setState({ key, data: null, error }),
    )
    return () => {
      off = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- key đã gồm deps
  }, [key])

  const reload = useCallback(() => setTick((t) => t + 1), [])
  return { data: state.data, error: state.error, loading: state.key !== key, reload }
}
