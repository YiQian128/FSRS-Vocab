let sharedAudio: HTMLAudioElement | null = null

export type AudioAccent = 'US' | 'UK'

type AudioVariants = {
  audioUs?: string | null
  audioUk?: string | null
}

const resolveAudioUrl = (url?: string | null) => {
  const value = url?.trim()
  if (!value) return null
  if (typeof window === 'undefined') return value
  if (/^(https?:|data:|blob:)/i.test(value)) return value
  if (value.startsWith('//')) return `${window.location.protocol}${value}`
  try {
    return new URL(value, window.location.origin).toString()
  } catch {
    return value
  }
}

const pickSpeechVoice = (accent: AudioAccent) => {
  if (typeof window === 'undefined' || !('speechSynthesis' in window)) return null
  const voices = window.speechSynthesis.getVoices()
  if (!voices.length) return null
  const exactLang = accent === 'UK' ? 'en-gb' : 'en-us'
  const fuzzyName = accent === 'UK' ? /(uk|brit|england|english \(united kingdom\))/i : /(us|america|english \(united states\))/i
  return (
    voices.find((voice) => voice.lang.toLowerCase() === exactLang) ??
    voices.find((voice) => fuzzyName.test(`${voice.name} ${voice.lang}`)) ??
    voices.find((voice) => voice.lang.toLowerCase().startsWith('en-')) ??
    null
  )
}

const speakText = (text?: string | null, accent: AudioAccent = 'US') => {
  const value = text?.trim()
  if (!value || typeof window === 'undefined' || !('speechSynthesis' in window) || typeof SpeechSynthesisUtterance === 'undefined') {
    return false
  }
  const utterance = new SpeechSynthesisUtterance(value)
  utterance.lang = accent === 'UK' ? 'en-GB' : 'en-US'
  const voice = pickSpeechVoice(accent)
  if (voice) {
    utterance.voice = voice
  }
  window.speechSynthesis.cancel()
  window.speechSynthesis.speak(utterance)
  return true
}

export const playAudio = async (url?: string | null, text?: string | null, accent: AudioAccent = 'US') => {
  const resolvedUrl = resolveAudioUrl(url)
  if (!resolvedUrl) {
    speakText(text, accent)
    return
  }
  if (!sharedAudio) {
    sharedAudio = new Audio()
  }
  sharedAudio.src = resolvedUrl
  try {
    await sharedAudio.play()
  } catch {
    speakText(text, accent)
  }
}

export const pickAudioByAccent = (accent: AudioAccent, variants: AudioVariants) => {
  return accent === 'UK'
    ? variants.audioUk ?? variants.audioUs ?? null
    : variants.audioUs ?? variants.audioUk ?? null
}

export const pickAudioByPreference = (preference: AudioAccent | undefined, variants: AudioVariants) => {
  return pickAudioByAccent(preference === 'UK' ? 'UK' : 'US', variants)
}
