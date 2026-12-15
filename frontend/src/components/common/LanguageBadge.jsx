import { Tag } from 'antd'

/** language / level là chuỗi hiển thị lấy thẳng từ BE (languageName, levelName). */
export default function LanguageBadge({ language, level }) {
  return (
    <Tag variant="filled" style={{ background: '#EAF3FB', color: '#22689C', margin: 0, fontWeight: 500, fontSize: 12 }}>
      {language}
      {level ? ` • ${level}` : ''}
    </Tag>
  )
}
