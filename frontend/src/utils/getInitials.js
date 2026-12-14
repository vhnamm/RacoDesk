// Student: last two words (Nguyễn Minh Anh -> MA). Staff: first + last word (Lê Hoàng Bảo -> LB).
export function getInitials(name = '', role = 'STUDENT') {
  const words = name.trim().split(/\s+/).filter(Boolean)
  if (words.length === 0) return ''
  if (words.length === 1) return words[0][0].toUpperCase()
  const pair = role === 'STAFF' ? [words[0], words[words.length - 1]] : words.slice(-2)
  return pair.map((w) => w[0]).join('').toUpperCase()
}
