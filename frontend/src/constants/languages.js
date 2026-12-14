export const LANGUAGES = {
  EN: { key: 'EN', name: 'Tiếng Anh', mascotAlt: 'Linh vật tiếng Anh' },
  JA: { key: 'JA', name: 'Tiếng Nhật', mascotAlt: 'Linh vật tiếng Nhật' },
  KO: { key: 'KO', name: 'Tiếng Hàn', mascotAlt: 'Linh vật tiếng Hàn' },
  ZH: { key: 'ZH', name: 'Tiếng Trung', mascotAlt: 'Linh vật tiếng Trung' },
  DE: { key: 'DE', name: 'Tiếng Đức', mascotAlt: 'Linh vật tiếng Đức' },
}

export const LANGUAGE_OPTIONS = Object.values(LANGUAGES).map((l) => ({ value: l.key, label: l.name }))

export const LEVEL_OPTIONS = ['IELTS 6.5+', 'TOEIC 650+', 'Giao tiếp B1', 'JLPT N4', 'JLPT N3', 'TOPIK II', 'HSK 3', 'HSK 4', 'A2', 'B1'].map((v) => ({
  value: v,
  label: v,
}))

export const DURATION_OPTIONS = [2, 3, 4, 6].map((m) => ({ value: m, label: `${m} tháng` }))

export const FORMAT_OPTIONS = ['Trực tiếp', 'Online', 'Hybrid'].map((v) => ({ value: v, label: v }))
