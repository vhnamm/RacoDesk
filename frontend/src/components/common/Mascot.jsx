import { BRAND, MASCOTS } from '../../constants/brand'

const KEY_BY_NAME = { 'Tiếng Anh': 'EN', 'Tiếng Nhật': 'JA', 'Tiếng Hàn': 'KO', 'Tiếng Trung': 'ZH', 'Tiếng Đức': 'DE' }

/** Linh vật theo ngôn ngữ (language = languageName của BE, vd "Tiếng Anh"). Không có thì dùng logo. */
export default function Mascot({ language, size = 112, className = '' }) {
  const src = MASCOTS[KEY_BY_NAME[language]] || BRAND.logo
  const alt = language ? `Linh vật ${language.toLowerCase()}` : 'RacoDesk'
  return <img className={className} src={src} alt={alt} width={size} height={size} style={{ objectFit: 'contain', display: 'block' }} />
}
