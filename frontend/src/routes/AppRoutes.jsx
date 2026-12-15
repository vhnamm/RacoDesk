import { Navigate, Route, Routes } from 'react-router-dom'
import AdminLayout from '../components/layout/AdminLayout'
import StudentLayout from '../components/layout/StudentLayout'
import { useAuth } from '../context/AuthContext'
import CourseManagePage from '../pages/admin/CourseManagePage'
import TeacherManagePage from '../pages/admin/TeacherManagePage'
import StaffAnalyticsPage from '../pages/admin/StaffAnalyticsPage'
import StaffClassesPage from '../pages/admin/StaffClassesPage'
import StaffRegistrationsPage from '../pages/admin/StaffRegistrationsPage'
import StudentListPage from '../pages/admin/StudentListPage'
import LoginPage from '../pages/auth/LoginPage'
import RegisterPage from '../pages/auth/RegisterPage'
import CourseCatalogPage from '../pages/student/CourseCatalogPage'
import CourseDetailPage from '../pages/student/CourseDetailPage'
import EnrolledClassesPage from '../pages/student/EnrolledClassesPage'
import StudentHomePage from '../pages/student/StudentHomePage'
import StudentProfilePage from '../pages/student/StudentProfilePage'
import { homePathOf } from './homePath'
import ProtectedRoute from './ProtectedRoute'

function RootRedirect() {
  const { user } = useAuth()
  return <Navigate to={user ? homePathOf(user.role) : '/login'} replace />
}

export default function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<RootRedirect />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route
        path="/student"
        element={
          <ProtectedRoute role="STUDENT">
            <StudentLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="home" replace />} />
        <Route path="home" element={<StudentHomePage />} />
        <Route path="courses" element={<CourseCatalogPage />} />
        <Route path="courses/:courseId" element={<CourseDetailPage />} />
        <Route path="my-registrations" element={<EnrolledClassesPage />} />
        <Route path="profile" element={<StudentProfilePage />} />
      </Route>

      <Route
        path="/admin"
        element={
          <ProtectedRoute role="STAFF">
            <AdminLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="dashboard" replace />} />
        <Route path="dashboard" element={<StaffAnalyticsPage />} />
        <Route path="courses" element={<CourseManagePage />} />
        <Route path="teachers" element={<TeacherManagePage />} />
        <Route path="classes" element={<StaffClassesPage />} />
        <Route path="registrations" element={<StaffRegistrationsPage />} />
        <Route path="students" element={<StudentListPage />} />
      </Route>

      <Route path="*" element={<RootRedirect />} />
    </Routes>
  )
}
