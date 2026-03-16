import { LitElement, html } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import '../components/a4-sheet-v2'
import { appStore } from '../state/store'
import { actions } from '../state/actions'
import { api } from '../services/api'
import { wsClient } from '../services/ws-client'
import { refreshDashboardStatsRest } from '../state/dashboard-sync'
import { pickAudioByAccent, pickAudioByPreference, playAudio } from '../utils/audio'
import { iconArrowLeft } from '../utils/icons'
import type { A4WordItem } from '../components/a4-sheet-v2'
import type { StudyGroupItemResp, WordDetailResp } from '../types'
import { navigate } from '../router'
import { loadAuth } from '../utils/storage'

type OverlayMeaningRow = {
  pos: string | null
  text: string
}

@customElement('page-study-a4')
export class PageStudyA4 extends LitElement {
  @state() private group = appStore.getState().study.group
  @state() private settings = appStore.getState().settings.data
  @state() private revealed = 0
  @state() private reusePositions = true
  @state() private layoutTrigger = 0
  @state() private popupMap: Record<number, string> = {}
  @state() private overlayWord: StudyGroupItemResp | null = null
  @state() private overlayDetail: WordDetailResp | null = null
  @state() private pending = false
  @state() private restoring = false
  private detailCache = new Map<number, WordDetailResp>()
  private unsubscribe?: () => void
  private readonly enterClass =
    appStore.getState().ui.routeTransition === 'learn'
      ? 'enter-from-learn'
      : appStore.getState().ui.routeTransition === 'review'
        ? 'enter-from-review'
        : ''

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      const nextGroup = state.study.group
      const groupChanged = nextGroup !== this.group
      this.group = nextGroup
      this.settings = state.settings.data
      if (groupChanged) this.requestUpdate()
    })
    void this.restoreStudySession()
    window.addEventListener('keydown', this.onKeydown)
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    window.removeEventListener('keydown', this.onKeydown)
    super.disconnectedCallback()
  }

  private get words(): A4WordItem[] {
    return (this.group?.items ?? []).map((item) => ({
      wordId: item.wordId,
      word: item.word,
      coreMeaning: item.coreMeaning
    }))
  }

  private async restoreStudySession() {
    if (this.group) return
    const token = appStore.getState().auth.token || loadAuth().token
    if (!token) return

    const type = (
      new URLSearchParams(window.location.search).get('type') ||
      appStore.getState().study.mode ||
      null
    ) as 'NEW' | 'REVIEW' | null

    this.restoring = true
    if (wsClient.isConnected()) {
      try {
        await wsClient.sendStudySync(type)
      } catch {}
      finally {
        this.restoring = false
      }
      return
    }

    try {
      const connected = await wsClient.ensureConnected(token, 8000)
      if (!connected || this.group) return
      await wsClient.sendStudySync(type)
    } catch (error) {
      console.warn('[study-a4] restore sync failed', error)
    } finally {
      this.restoring = false
    }
  }

  private onRevealChange(e: CustomEvent<number>) {
    this.revealed = e.detail
  }

  private async onWordClick(e: CustomEvent<A4WordItem>) {
    const item = e.detail
    try {
      const detail = await this.getWordDetail(item.wordId)
      void playAudio(this.getAudio(detail), detail.word, this.getPreferredAccent())
      if (this.popupMap[item.wordId]) return
      const meaning = detail.examMeaning ?? detail.coreMeaning ?? item.coreMeaning
      this.popupMap = { ...this.popupMap, [item.wordId]: meaning }
    } catch {
      this.popupMap = { ...this.popupMap, [item.wordId]: item.coreMeaning }
    }
  }

  private async onWordDblClick(e: CustomEvent<A4WordItem>) {
    const item = e.detail
    try {
      const detail = await this.getWordDetail(item.wordId)
      this.overlayWord = this.group?.items.find((word) => word.wordId === item.wordId) || null
      this.overlayDetail = detail
      if (this.settings?.autoPlayAudio === 1) {
        void playAudio(this.getAudio(detail), detail.word, this.getPreferredAccent())
      }
    } catch {
      actions.addToast('加载单词详情失败', 'error')
    }
  }

  private async getWordDetail(wordId: number) {
    const cached = this.detailCache.get(wordId)
    if (cached) return cached
    const detail = await api.words.detail(wordId)
    if (this.detailCache.size >= 100) {
      const oldest = this.detailCache.keys().next().value
      if (oldest !== undefined) this.detailCache.delete(oldest)
    }
    this.detailCache.set(wordId, detail)
    return detail
  }

  private getPreferredAccent() {
    return this.settings?.voicePreference ?? 'US'
  }

  private getAudio(detail: WordDetailResp | null, accent?: 'US' | 'UK') {
    if (!detail) return null
    return accent
      ? pickAudioByAccent(accent, detail)
      : pickAudioByPreference(this.getPreferredAccent(), detail)
  }

  private async grade(rating: number) {
    if (!this.overlayWord || this.pending) return
    this.pending = true
    try {
      await wsClient.sendStudyGrade({
        wordId: this.overlayWord.wordId,
        grade: rating as 1 | 2 | 3 | 4,
        reviewDurationMs: 1200
      })
      void refreshDashboardStatsRest()
      this.overlayWord = null
      this.overlayDetail = null
    } catch {
      actions.addToast('评分失败，请重试', 'error')
    } finally {
      this.pending = false
    }
  }

  private closeOverlay() {
    this.overlayWord = null
    this.overlayDetail = null
  }

  private onKeydown = (e: KeyboardEvent) => {
    if (e.key === 'Escape' && this.overlayWord) {
      this.closeOverlay()
      return
    }
    if (this.overlayWord && ['1', '2', '3', '4'].includes(e.key)) {
      void this.grade(Number(e.key))
    }
  }

  private async switchMode(mode: 'STEP' | 'FULL') {
    if (this.settings?.a4DisplayMode === mode) return
    try {
      if (wsClient.isConnected()) {
        await wsClient.sendSettingsUpdate({ a4DisplayMode: mode })
      } else {
        const updated = await api.settings.update({ a4DisplayMode: mode })
        actions.setSettings(updated)
      }
    } catch {
      actions.addToast('切换显示模式失败', 'error')
    }
  }

  private toggleReusePositions() {
    this.reusePositions = !this.reusePositions
  }

  private formatOverlayMeanings(raw: string): OverlayMeaningRow[] {
    const text = raw.replace(/\s+/g, ' ').trim()
    if (!text) return [{ pos: null, text: '暂无释义' }]

    const posPattern = /\b(adj|adv|n|v|vt|vi|prep|pron|conj|int|num|art|aux|modal)\./gi
    const matches = Array.from(text.matchAll(posPattern))
    if (matches.length === 0) return [{ pos: null, text }]

    const rows: OverlayMeaningRow[] = []
    for (let i = 0; i < matches.length; i += 1) {
      const match = matches[i]
      const pos = match[0]
      const start = match.index ?? 0
      const contentStart = start + pos.length
      const end = i + 1 < matches.length ? (matches[i + 1].index ?? text.length) : text.length
      const body = text
        .slice(contentStart, end)
        .replace(/^[\s;；、,，:：]+/, '')
        .trim()
      if (!body) continue
      rows.push({ pos, text: body })
    }

    return rows.length > 0 ? rows : [{ pos: null, text }]
  }

  render() {
    const total = this.group?.groupSize ?? this.words.length
    const current = Math.min(this.revealed, total)
    const progressPct = total > 0 ? Math.round((current / total) * 100) : 0
    const noWords = this.words.length === 0
    const overlayMeaning = (
      this.overlayDetail?.examMeaning ||
      this.overlayDetail?.coreMeaning ||
      this.overlayDetail?.fullMeaning ||
      ''
    ).trim()
    const overlayMeaningRows = this.formatOverlayMeanings(overlayMeaning)
    const goBack = () => {
      const mode = appStore.getState().study.mode
      actions.setRouteTransition(mode === 'NEW' ? 'learn' : 'review')
      navigate('/')
    }

    return html`
      <section class="study-page a4-page ${this.enterClass}">
        <header class="study-header">
          <button class="back-btn" @click=${goBack} aria-label="返回">
            ${iconArrowLeft}<span class="back-btn-label">返回</span>
          </button>

          <div class="study-progress-wrap" aria-label="学习进度 ${current}/${total}">
            <div class="study-progress-bar">
              <div class="study-progress-fill" style="width:${progressPct}%"></div>
            </div>
            <span class="study-progress-count">${current}/${total}</span>
          </div>

          <button class="btn ghost study-switch-btn" @click=${() => navigate('/study/card')} aria-label="切换到卡片模式">
            <span class="study-switch-label study-switch-label--full">切换卡片</span>
            <span class="study-switch-label study-switch-label--compact">卡片</span>
          </button>
        </header>

        <div class="a4-toolbar">
          <div class="a4-toolbar-group">
            <div class="segmented a4-mode-switch">
              <button
                class=${this.settings?.a4DisplayMode === 'STEP' ? 'active' : ''}
                @click=${() => this.switchMode('STEP')}
              >
                逐步铺开
              </button>
              <button
                class=${this.settings?.a4DisplayMode === 'FULL' ? 'active' : ''}
                @click=${() => this.switchMode('FULL')}
              >
                全部显示
              </button>
            </div>
          </div>
          <div class="a4-toolbar-group a4-toolbar-group--actions">
            <button
              class="btn ghost a4-action-btn ${this.reusePositions ? 'active' : ''}"
              aria-pressed=${this.reusePositions ? 'true' : 'false'}
              @click=${() => this.toggleReusePositions()}
            >
              复用上次位置
            </button>
            <button
              class="btn ghost a4-shuffle-btn"
              @click=${() => {
                this.reusePositions = false
                this.layoutTrigger += 1
              }}
            >
              重新排布
            </button>
          </div>
        </div>

        ${this.restoring && noWords
          ? html`
              <div class="card-study center a4-empty-state" style="padding:2rem;">
                <div class="skeleton" style="width:min(280px, 72%); height:22px; margin:0 auto 14px;"></div>
                <div class="skeleton" style="width:min(360px, 84%); height:14px; margin:0 auto 10px;"></div>
                <div class="skeleton" style="width:min(320px, 76%); height:14px; margin:0 auto;"></div>
              </div>
            `
          : noWords
            ? html`
                <div class="card-study center a4-empty-state" style="padding:2rem;">
                  <p class="muted">当前批次还没有可展示的单词。</p>
                  <p class="muted">返回首页开始学习或复习后，再进入 A4 模式查看整页排布。</p>
                  <button class="btn primary" @click=${() => navigate('/')}>返回首页</button>
                </div>
              `
            : html`
                <a4-sheet-v2
                  .words=${this.words}
                  .mode=${(this.settings?.a4DisplayMode ?? 'STEP') as 'STEP' | 'FULL'}
                  .popupSeconds=${this.settings?.a4PopupSeconds ?? 3}
                  .reusePositions=${this.reusePositions}
                  .layoutTrigger=${this.layoutTrigger}
                  .popupMap=${this.popupMap}
                  @reveal-change=${this.onRevealChange}
                  @word-click=${this.onWordClick}
                  @word-dblclick=${this.onWordDblClick}
                ></a4-sheet-v2>
              `}

        ${this.overlayWord && this.overlayDetail
          ? html`
              <div class="overlay" @click=${() => this.closeOverlay()}>
                <div class="overlay-card" @click=${(e: Event) => e.stopPropagation()}>
                  <div class="a4-overlay-head">
                    <button class="a4-overlay-word-button" type="button" @click=${() => playAudio(this.getAudio(this.overlayDetail), this.overlayDetail?.word, this.getPreferredAccent())}>
                      ${this.overlayDetail.word}
                    </button>
                    ${this.overlayDetail.phoneticUs || this.overlayDetail.phoneticUk
                      ? html`
                          <div class="a4-overlay-phonetics">
                            ${this.overlayDetail.phoneticUs
                              ? html`<button class="phonetics-tag--us" type="button" @click=${() => playAudio(this.getAudio(this.overlayDetail, 'US'), this.overlayDetail?.word, 'US')}>US&nbsp;/${this.overlayDetail.phoneticUs}/</button>`
                              : ''}
                            ${this.overlayDetail.phoneticUk
                              ? html`<button class="phonetics-tag--uk" type="button" @click=${() => playAudio(this.getAudio(this.overlayDetail, 'UK'), this.overlayDetail?.word, 'UK')}>UK&nbsp;/${this.overlayDetail.phoneticUk}/</button>`
                              : ''}
                          </div>
                        `
                      : null}
                  </div>
                  <div class="a4-overlay-meaning-card">
                    <div class="a4-overlay-meaning">
                      ${overlayMeaningRows.map(
                        (row) => html`
                          <div class="a4-overlay-meaning-row">
                            ${row.pos ? html`<span class="a4-overlay-meaning-pos">${row.pos}</span>` : null}
                            <span class="a4-overlay-meaning-text">${row.text}</span>
                          </div>
                        `
                      )}
                    </div>
                  </div>
                  <div class="a4-rating-row">
                    <button class="a4-rating-btn a4-rating-btn--again" ?disabled=${this.pending} @click=${() => this.grade(1)}>
                      <span>重来</span>
                    </button>
                    <button class="a4-rating-btn a4-rating-btn--hard" ?disabled=${this.pending} @click=${() => this.grade(2)}>
                      <span>困难</span>
                    </button>
                    <button class="a4-rating-btn a4-rating-btn--good" ?disabled=${this.pending} @click=${() => this.grade(3)}>
                      <span>良好</span>
                    </button>
                    <button class="a4-rating-btn a4-rating-btn--easy" ?disabled=${this.pending} @click=${() => this.grade(4)}>
                      <span>简单</span>
                    </button>
                  </div>
                  <button class="btn ghost a4-overlay-close" @click=${() => this.closeOverlay()}>关闭</button>
                </div>
              </div>
            `
          : null}
      </section>
    `
  }
}
