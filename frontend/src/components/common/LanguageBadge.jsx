import { Tag } from 'antd'
import { LANGUAGES } from '../../constants/languages'

export default function LanguageBadge({ language, level }) {
  const name = LANGUAGES[language]?.name || language
  return (
    <Tag variant="filled" style={{ background: '#EAF3FB', color: '#22689C', margin: 0, fontWeight: 500, fontSize: 12 }}>
      {name}
      {level ? ` • ${level}` : ''}
    </Tag>
  )
}
