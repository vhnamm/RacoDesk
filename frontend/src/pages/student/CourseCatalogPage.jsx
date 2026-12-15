import { SearchOutlined } from '@ant-design/icons'
import { Button, Col, Input, InputNumber, Row, Select, Spin } from 'antd'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import CodeText from '../../components/common/CodeText'
import LanguageBadge from '../../components/common/LanguageBadge'
import PageHeader from '../../components/common/PageHeader'
import catalogApi from '../../api/catalogApi'
import { DURATION_OPTIONS, FORMAT_LABEL } from '../../constants/languages'
import useApi from '../../hooks/useApi'
import useDebounce from '../../hooks/useDebounce'
import { formatCurrency } from '../../utils/formatCurrency'
import styles from './CourseCatalogPage.module.scss'

const EMPTY = { keyword: '', languageId: undefined, levelId: undefined, duration: undefined, feeFrom: null, feeTo: null }
const FEE_ERROR = 'Học phí "Từ" phải nhỏ hơn hoặc bằng "Đến"'
const thousands = (v) => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')
const parseNumber = (v) => v?.replace(/\./g, '')

function Mortarboard() {
  return (
    <svg className={styles.watermark} viewBox="0 0 120 90" aria-hidden="true" focusable="false">
      <path d="M60 6 2 34l58 28 58-28L60 6Z" fill="#2573AC" />
      <path d="M26 52v22c0 7 15 14 34 14s34-7 34-14V52L60 70 26 52Z" fill="#2573AC" />
      <path d="M112 38v32" stroke="#2573AC" strokeWidth="5" strokeLinecap="round" />
    </svg>
  )
}

export default function CourseCatalogPage() {
  const [filters, setFilters] = useState(EMPTY)
  const [forcedKeyword, setForcedKeyword] = useState(null)
  const debouncedKeyword = useDebounce(filters.keyword, 300)
  const keyword = (forcedKeyword ?? debouncedKeyword).trim()
  const [feeError, setFeeError] = useState('')
  const { data: languages } = useApi(() => catalogApi.languages(), [])
  const feeInvalid = filters.feeFrom != null && filters.feeTo != null && filters.feeFrom > filters.feeTo
  const { data: page, loading } = useApi(
    () => catalogApi.courses({
      size: 100,
      keyword: keyword || undefined,
      languageId: filters.languageId,
      levelId: filters.levelId,
      durationMonths: filters.duration,
      feeMin: feeInvalid ? undefined : filters.feeFrom ?? undefined,
      feeMax: feeInvalid ? undefined : filters.feeTo ?? undefined,
    }),
    [keyword, filters.languageId, filters.levelId, filters.duration, filters.feeFrom, filters.feeTo, feeInvalid],
  )
  const result = page?.content ?? []
  const languageOptions = (languages ?? []).map((l) => ({ value: l.id, label: l.name }))
  const levelOptions = (languages ?? []).find((l) => l.id === filters.languageId)?.levels.map((lv) => ({ value: lv.id, label: lv.name })) ?? []

  const setFilter = (patch) => {
    setForcedKeyword(null)
    setFilters((prev) => ({ ...prev, ...patch }))
  }
  const applyKeyword = () => setForcedKeyword(filters.keyword)
  const reset = () => {
    setForcedKeyword(null)
    setFilters(EMPTY)
  }
  const navigate = useNavigate()

  const validateFee = () => setFeeError(feeInvalid ? FEE_ERROR : '')
  const changeFee = (patch) => {
    setFeeError('')
    setFilter(patch)
  }
  const handleReset = () => {
    setFeeError('')
    reset()
  }
  const openCourse = (course) => navigate(`/student/courses/${course.id}`)

  return (
    <>
      <PageHeader title="Danh mục Khóa học & Lớp tuyển sinh" description="Chọn khóa học phù hợp theo ngôn ngữ, trình độ, lịch học và khoảng học phí" />

      <section className={styles.filters} aria-label="Bộ lọc khóa học">
        <Row gutter={[12, 12]} align="bottom">
          <Col xs={24} lg={8}>
            <label className={styles.label} htmlFor="course-keyword">Tìm kiếm khóa học</label>
            <Input
              id="course-keyword"
              allowClear
              prefix={<SearchOutlined />}
              placeholder="Tìm theo tên khóa hoặc mã khóa..."
              value={filters.keyword}
              onChange={(e) => setFilter({ keyword: e.target.value })}
              onPressEnter={applyKeyword}
              autoComplete="off"
            />
          </Col>
          <Col xs={24} sm={8} lg={4}>
            <label className={styles.label} htmlFor="course-language">Ngôn ngữ</label>
            <Select id="course-language" allowClear className={styles.full} placeholder="Tất cả ngôn ngữ" options={languageOptions} value={filters.languageId} onChange={(v) => setFilter({ languageId: v, levelId: undefined })} />
          </Col>
          <Col xs={24} sm={8} lg={4}>
            <label className={styles.label} htmlFor="course-level">Trình độ</label>
            <Select id="course-level" allowClear className={styles.full} placeholder="Tất cả trình độ" options={levelOptions} value={filters.levelId} onChange={(v) => setFilter({ levelId: v })} />
          </Col>
          <Col xs={24} sm={8} lg={4}>
            <label className={styles.label} htmlFor="course-duration">Thời gian học</label>
            <Select id="course-duration" allowClear className={styles.full} placeholder="Tất cả thời gian" options={DURATION_OPTIONS} value={filters.duration} onChange={(v) => setFilter({ duration: v })} />
          </Col>
          <Col xs={24} lg={4}>
            <div className={styles.actions}>
              <Button type="primary" onClick={applyKeyword}>Tìm kiếm</Button>
              <Button onClick={handleReset}>Đặt lại</Button>
            </div>
          </Col>
          <Col xs={24} lg={8}>
            <span className={styles.label} id="fee-label">Khoảng học phí (VNĐ)</span>
            <div className={styles.fee} role="group" aria-labelledby="fee-label">
              <InputNumber
                className={styles.full}
                min={0}
                step={100000}
                placeholder="Từ (VNĐ)"
                aria-label="Học phí từ"
                status={feeError ? 'error' : undefined}
                formatter={thousands}
                parser={parseNumber}
                value={filters.feeFrom}
                onChange={(v) => changeFee({ feeFrom: v })}
                onBlur={validateFee}
              />
              <span aria-hidden="true">—</span>
              <InputNumber
                className={styles.full}
                min={0}
                step={100000}
                placeholder="Đến (VNĐ)"
                aria-label="Học phí đến"
                status={feeError ? 'error' : undefined}
                formatter={thousands}
                parser={parseNumber}
                value={filters.feeTo}
                onChange={(v) => changeFee({ feeTo: v })}
                onBlur={validateFee}
              />
            </div>
            {feeError && <p className={styles.error} role="alert">{feeError}</p>}
          </Col>
        </Row>
      </section>

      <p className={styles.count} aria-live="polite">{`Tìm thấy ${result.length} khóa học`}</p>

      {loading && !page ? (
        <Spin />
      ) : result.length === 0 ? (
        <div className={styles.emptyBlock}>
          <p>Không có khóa học nào khớp bộ lọc</p>
          <Button type="primary" onClick={handleReset}>Xóa bộ lọc</Button>
        </div>
      ) : (
        <Row gutter={[24, 24]}>
          {result.map((course) => {
            const unavailable = !course.openClassCount
            return (
              <Col key={course.id} xs={24} md={12} xl={8}>
                <article className={styles.card}>
                  <Mortarboard />
                  <div className={styles.cardBody}>
                    <div className={styles.cardTop}>
                      <LanguageBadge language={course.languageName} level={course.levelName} />
                      <CodeText>{course.code}</CodeText>
                    </div>
                    <h3 className={styles.name}>
                      <Link to={`/student/courses/${course.id}`}>{course.name}</Link>
                    </h3>
                    <dl className={styles.facts}>
                      <div>
                        <dt>Trạng thái lớp</dt>
                        <dd className={unavailable ? styles.bad : styles.good}>{unavailable ? 'Tạm hết lớp' : `Đang mở ${course.openClassCount} lớp`}</dd>
                      </div>
                      <div>
                        <dt>Hình thức học</dt>
                        <dd>{FORMAT_LABEL[course.format] ?? course.format}</dd>
                      </div>
                    </dl>
                    <div className={styles.footer}>
                      <strong className={styles.price}>{formatCurrency(course.fee)}</strong>
                      <Button type="primary" onClick={() => openCourse(course)}>Xem lớp & Đăng ký</Button>
                    </div>
                  </div>
                </article>
              </Col>
            )
          })}
        </Row>
      )}
    </>
  )
}
