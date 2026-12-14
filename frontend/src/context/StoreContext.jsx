import { createContext, useCallback, useContext, useMemo, useState } from 'react'
import { ACTIVE_STATUSES } from '../constants/statuses'
import {
  classes as seedClasses,
  courses as seedCourses,
  notifications as seedNotifications,
  registrations as seedRegistrations,
  staffUsers,
  students as seedStudents,
} from '../mocks/mockData'
import { checkScheduleOverlap, formatSchedule } from '../utils/scheduleHelper'
import { generateRegistrationCode } from '../utils/generateCode'
import { TODAY } from '../utils/today'

const StoreContext = createContext(null)

const sameText = (a, b) => a.trim().toLowerCase() === b.trim().toLowerCase()

/**
 * In-memory store that backs every page while USE_MOCK = true.
 * Mutations throw `Error` with a Vietnamese message that pages show via message.error.
 */
export function StoreProvider({ children }) {
  const [courses, setCourses] = useState(seedCourses)
  const [classes, setClasses] = useState(seedClasses)
  const [students, setStudents] = useState(seedStudents)
  const [registrations, setRegistrations] = useState(seedRegistrations)
  const [notifications] = useState(seedNotifications)

  // ---------- selectors ----------
  const getCourse = useCallback((id) => courses.find((c) => c.id === id), [courses])
  const getClass = useCallback((id) => classes.find((c) => c.id === id), [classes])
  const getStudent = useCallback((id) => students.find((s) => s.id === id), [students])

  const confirmedCount = useCallback(
    (classId) => {
      const cls = classes.find((c) => c.id === classId)
      const real = registrations.filter((r) => r.classId === classId && r.status === 'CONFIRMED').length
      return (cls?.baseConfirmed ?? 0) + real
    },
    [classes, registrations],
  )
  const pendingCount = useCallback(
    (classId) => registrations.filter((r) => r.classId === classId && r.status === 'PENDING').length,
    [registrations],
  )

  /** { remaining, max, state: 'AVAILABLE' | 'ALMOST_FULL' | 'FULL' | 'CLOSED' } */
  const classSeats = useCallback(
    (cls) => {
      const max = cls.maxStudents
      const remaining = Math.max(0, max - confirmedCount(cls.id))
      let state = 'AVAILABLE'
      if (cls.ended || !cls.isOpen) state = 'CLOSED'
      else if (remaining <= 0) state = 'FULL'
      else if (remaining <= Math.max(1, Math.floor(max * 0.1))) state = 'ALMOST_FULL'
      return { remaining, max, state }
    },
    [confirmedCount],
  )

  const getOpenClassesOfCourse = useCallback((courseId) => classes.filter((c) => c.courseId === courseId && c.isOpen && !c.ended), [classes])

  /** { openCount, availableCount, unavailable } for the catalog badge. */
  const courseOpenInfo = useCallback(
    (courseId) => {
      const open = classes.filter((c) => c.courseId === courseId && c.isOpen && !c.ended)
      const available = open.filter((c) => classSeats(c).remaining > 0)
      return { openCount: open.length, availableCount: available.length, unavailable: available.length === 0 }
    },
    [classes, classSeats],
  )

  const hasActiveRegistration = useCallback(
    (studentId, classId) => registrations.some((r) => r.studentId === studentId && r.classId === classId && ACTIVE_STATUSES.includes(r.status)),
    [registrations],
  )

  const getRegistrationsOfStudent = useCallback((studentId) => registrations.filter((r) => r.studentId === studentId), [registrations])

  /** Classes the student already holds (PENDING/CONFIRMED) that overlap with `classId`. */
  const findStudentConflicts = useCallback(
    (studentId, classId) => {
      const target = classes.find((c) => c.id === classId)
      if (!target) return []
      return registrations
        .filter((r) => r.studentId === studentId && r.classId !== classId && ACTIVE_STATUSES.includes(r.status))
        .map((r) => classes.find((c) => c.id === r.classId))
        .filter((c) => c && !c.ended && checkScheduleOverlap(c.schedule, target.schedule))
    },
    [classes, registrations],
  )

  /** Teacher / room clashes of a draft class: { teacher: Class[], room: Class[] }. */
  const findScheduleConflicts = useCallback(
    ({ id, teacher, room, schedule, ignoreRoom }) => {
      const others = classes.filter((c) => c.id !== id && c.isOpen && !c.ended)
      const hasSchedule = schedule?.days?.length && schedule.start && schedule.end
      return {
        teacher: hasSchedule && teacher ? others.filter((c) => c.teacher === teacher && checkScheduleOverlap(c.schedule, schedule)) : [],
        room: hasSchedule && room && !ignoreRoom ? others.filter((c) => c.room === room && checkScheduleOverlap(c.schedule, schedule)) : [],
      }
    },
    [classes],
  )

  // ---------- auth & profile ----------
  const login = useCallback(
    ({ identifier, password }) => {
      const key = (identifier || '').trim().toLowerCase()
      const match = (u) => (u.email.toLowerCase() === key || u.phone === key || u.code.toLowerCase() === key) && u.password === password
      const staff = staffUsers.find(match)
      if (staff) return { ...staff, role: 'STAFF' }
      const student = students.find(match)
      if (student) return { ...student, role: 'STUDENT' }
      throw new Error('Email, số điện thoại hoặc mật khẩu chưa đúng. Kiểm tra lại và thử đăng nhập lần nữa')
    },
    [students],
  )

  const registerStudent = useCallback(
    ({ name, email, phone, password }) => {
      if (students.some((s) => sameText(s.email, email))) throw new Error('Email này đã có tài khoản. Dùng email khác hoặc đăng nhập')
      if (students.some((s) => s.phone === phone)) throw new Error('Số điện thoại này đã có tài khoản. Dùng số khác hoặc đăng nhập')
      const student = { id: `HV2028${String(students.length + 1).padStart(2, '0')}`, name, email, phone, password, birthDate: null }
      student.code = student.id
      setStudents((prev) => [...prev, student])
      return student
    },
    [students],
  )

  const updateStudent = useCallback(
    (id, patch) => {
      if (patch.email && students.some((s) => s.id !== id && sameText(s.email, patch.email))) throw new Error('Email này đã được tài khoản khác sử dụng')
      if (patch.phone && students.some((s) => s.id !== id && s.phone === patch.phone)) throw new Error('Số điện thoại này đã được tài khoản khác sử dụng')
      setStudents((prev) => prev.map((s) => (s.id === id ? { ...s, ...patch } : s)))
    },
    [students],
  )

  const changePassword = useCallback(
    (id, { currentPassword, newPassword }) => {
      const student = students.find((s) => s.id === id)
      if (!student || student.password !== currentPassword) throw new Error('Mật khẩu hiện tại chưa đúng')
      setStudents((prev) => prev.map((s) => (s.id === id ? { ...s, password: newPassword } : s)))
    },
    [students],
  )

  // ---------- courses ----------
  const addCourse = useCallback(
    (payload) => {
      if (courses.some((c) => sameText(c.code, payload.code))) throw new Error('Mã khóa học đã tồn tại')
      const course = { ...payload, id: payload.code }
      setCourses((prev) => [...prev, course])
      return course
    },
    [courses],
  )
  const updateCourse = useCallback(
    (id, payload) => {
      if (courses.some((c) => c.id !== id && sameText(c.code, payload.code))) throw new Error('Mã khóa học đã tồn tại')
      setCourses((prev) => prev.map((c) => (c.id === id ? { ...c, ...payload } : c)))
    },
    [courses],
  )
  const deleteCourse = useCallback(
    (id) => {
      const count = classes.filter((c) => c.courseId === id).length
      if (count > 0) throw new Error(`Khóa học đang có ${count} lớp, không thể xóa`)
      setCourses((prev) => prev.filter((c) => c.id !== id))
    },
    [classes],
  )

  // ---------- classes ----------
  const assertNoScheduleConflict = useCallback(
    (draft) => {
      const found = findScheduleConflicts({ ...draft, ignoreRoom: draft.room === 'Online (Zoom)' })
      if (found.teacher.length) {
        const c = found.teacher[0]
        throw new Error(`Trùng lịch giảng viên ${draft.teacher} với lớp ${c.code} (${formatSchedule(c.schedule, { full: true })})`)
      }
      if (found.room.length) throw new Error(`${draft.room} đang được lớp ${found.room[0].code} sử dụng cùng khung giờ`)
    },
    [findScheduleConflicts],
  )

  const addClass = useCallback(
    (payload) => {
      if (classes.some((c) => sameText(c.code, payload.code))) throw new Error('Mã lớp đã tồn tại')
      assertNoScheduleConflict(payload)
      const cls = { ...payload, id: payload.code, baseConfirmed: 0, isOpen: true, ended: false }
      setClasses((prev) => [...prev, cls])
      return cls
    },
    [classes, assertNoScheduleConflict],
  )
  const updateClass = useCallback(
    (id, payload) => {
      if (classes.some((c) => c.id !== id && sameText(c.code, payload.code))) throw new Error('Mã lớp đã tồn tại')
      if (payload.maxStudents < confirmedCount(id)) throw new Error('Sĩ số tối đa không được nhỏ hơn số học viên đã xác nhận')
      assertNoScheduleConflict({ ...payload, id })
      setClasses((prev) => prev.map((c) => (c.id === id ? { ...c, ...payload } : c)))
    },
    [classes, confirmedCount, assertNoScheduleConflict],
  )
  const deleteClass = useCallback(
    (id) => {
      if (registrations.some((r) => r.classId === id && ACTIVE_STATUSES.includes(r.status))) throw new Error('Lớp còn đăng ký hiệu lực, không thể xóa')
      setClasses((prev) => prev.filter((c) => c.id !== id))
    },
    [registrations],
  )

  // ---------- registrations ----------
  const createRegistration = useCallback(
    (studentId, classId) => {
      const cls = classes.find((c) => c.id === classId)
      if (!cls) throw new Error('Không tìm thấy lớp học')
      const { state } = classSeats(cls)
      if (state === 'FULL') throw new Error('Lớp đã hết chỗ')
      if (state === 'CLOSED') throw new Error('Lớp không còn nhận đăng ký')
      if (hasActiveRegistration(studentId, classId)) throw new Error('Bạn đã đăng ký lớp này')
      const code = generateRegistrationCode(registrations.map((r) => r.code))
      const reg = {
        id: code, code, studentId, classId, status: 'PENDING', rejectReason: '', sessionsDone: 0,
        createdAt: `${TODAY.format('YYYY-MM-DD')}T${new Date().toTimeString().slice(0, 8)}`,
      }
      setRegistrations((prev) => [...prev, reg])
      return reg
    },
    [classes, classSeats, hasActiveRegistration, registrations],
  )

  const canCancelRegistration = useCallback(
    (reg) => {
      const cls = classes.find((c) => c.id === reg.classId)
      return ACTIVE_STATUSES.includes(reg.status) && !!cls && TODAY.isBefore(cls.startDate, 'day')
    },
    [classes],
  )

  const cancelRegistration = useCallback(
    (id) => {
      const reg = registrations.find((r) => r.id === id)
      if (!reg) throw new Error('Không tìm thấy đăng ký')
      if (!canCancelRegistration(reg)) throw new Error('Không thể hủy sau khai giảng')
      setRegistrations((prev) => prev.map((r) => (r.id === id ? { ...r, status: 'CANCELLED' } : r)))
    },
    [registrations, canCancelRegistration],
  )

  const confirmRegistration = useCallback(
    (id) => {
      const reg = registrations.find((r) => r.id === id)
      if (!reg || reg.status !== 'PENDING') throw new Error('Đơn không còn ở trạng thái chờ xác nhận')
      const cls = classes.find((c) => c.id === reg.classId)
      if (confirmedCount(cls.id) >= cls.maxStudents) throw new Error('Lớp đã đạt sĩ số tối đa, không thể xác nhận thêm')
      setRegistrations((prev) => prev.map((r) => (r.id === id ? { ...r, status: 'CONFIRMED' } : r)))
    },
    [registrations, classes, confirmedCount],
  )

  const rejectRegistration = useCallback(
    (id, reason) => {
      const reg = registrations.find((r) => r.id === id)
      if (!reg || reg.status !== 'PENDING') throw new Error('Đơn không còn ở trạng thái chờ xác nhận')
      setRegistrations((prev) => prev.map((r) => (r.id === id ? { ...r, status: 'REJECTED', rejectReason: reason } : r)))
    },
    [registrations],
  )

  const value = useMemo(
    () => ({
      courses, classes, students, registrations, notifications,
      getCourse, getClass, getStudent, confirmedCount, pendingCount, classSeats, getOpenClassesOfCourse, courseOpenInfo,
      hasActiveRegistration, getRegistrationsOfStudent, findStudentConflicts, findScheduleConflicts,
      login, registerStudent, updateStudent, changePassword,
      addCourse, updateCourse, deleteCourse,
      addClass, updateClass, deleteClass,
      createRegistration, canCancelRegistration, cancelRegistration, confirmRegistration, rejectRegistration,
    }),
    [
      courses, classes, students, registrations, notifications,
      getCourse, getClass, getStudent, confirmedCount, pendingCount, classSeats, getOpenClassesOfCourse, courseOpenInfo,
      hasActiveRegistration, getRegistrationsOfStudent, findStudentConflicts, findScheduleConflicts,
      login, registerStudent, updateStudent, changePassword,
      addCourse, updateCourse, deleteCourse,
      addClass, updateClass, deleteClass,
      createRegistration, canCancelRegistration, cancelRegistration, confirmRegistration, rejectRegistration,
    ],
  )

  return <StoreContext.Provider value={value}>{children}</StoreContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useStore() {
  return useContext(StoreContext)
}
