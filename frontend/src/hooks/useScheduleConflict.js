import { useMemo } from 'react'
import { useStore } from '../context/StoreContext'
import { ONLINE_ROOM } from '../constants/rooms'

/** Live teacher/room conflict detection for the class form. */
export default function useScheduleConflict({ id, teacher, room, days, slot }) {
  const { findScheduleConflicts } = useStore()
  return useMemo(() => {
    if (!slot || !days?.length) return { teacher: [], room: [] }
    const [start, end] = slot.split('-')
    return findScheduleConflicts({ id, teacher, room, schedule: { days, start, end }, ignoreRoom: room === ONLINE_ROOM })
  }, [findScheduleConflicts, id, teacher, room, days, slot])
}
