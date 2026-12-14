import { BRAND, MASCOTS } from '../../constants/brand'
import { LANGUAGES } from '../../constants/languages'

/** Language mascot from public/. Falls back to the brand logo when no mascot exists. */
export default function Mascot({ language, size = 112, className = '' }) {
  const src = MASCOTS[language] || BRAND.logo
  const alt = LANGUAGES[language]?.mascotAlt || 'LingoCenter'
  return <img className={className} src={src} alt={alt} width={size} height={size} style={{ objectFit: 'contain', display: 'block' }} />
}
