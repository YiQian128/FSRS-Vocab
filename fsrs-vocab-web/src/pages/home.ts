import { LitElement, html } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import { actions } from '../state/actions'
import { api } from '../services/api'
import { navigate } from '../router'
import { appStore } from '../state/store'
import { wsClient } from '../services/ws-client'
import '../components/auth-modal'

@customElement('page-home')
export class PageHome extends LitElement {
  @state() private summary = appStore.getState().study.summary
  @state() private today = appStore.getState().study.today
  @state() private settings = appStore.getState().settings.data
  @state() private heatmap = appStore.getState().study.heatmap
  @state() private auth = appStore.getState().auth
  @state() private heroWord: { word: string; meaning: string } | null = null
  @state() private heroLoading = false
  @state() private heroOut = false
  @state() private pendingStart = appStore.getState().study.pendingStart
  @state() private startingType: 'NEW' | 'REVIEW' | null = null
  private heroFetched = false
  private unsubscribe?: () => void

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.summary = state.study.summary
      this.today = state.study.today
      this.settings = state.settings.data
      this.heatmap = state.study.heatmap
      this.auth = state.auth
      this.pendingStart = state.study.pendingStart

      if (!this.heroFetched && state.wordbook.list.length > 0 && state.auth.token) {
        this.heroFetched = true
        void this.fetchHeroWord()
      }
    })

    const state = appStore.getState()
    if (!this.heroFetched && state.wordbook.list.length > 0 && state.auth.token) {
      this.heroFetched = true
      void this.fetchHeroWord()
    }
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    super.disconnectedCallback()
  }

  private async fetchHeroWord() {
    const state = appStore.getState()
    const currentWordbook = state.wordbook.list.find((wordbook) => wordbook.current)
    const groupSize = state.settings.data?.groupSize ?? 20
    if (!currentWordbook || currentWordbook.totalWords === 0 || !state.auth.token) return

    this.heroLoading = true
    try {
      const totalLists = Math.max(1, Math.ceil(currentWordbook.totalWords / groupSize))
      const listNo = Math.floor(Math.random() * totalLists) + 1
      const response = await api.words.group(listNo, currentWordbook.id)
      const item = response.items[Math.floor(Math.random() * response.items.length)]
      if (item?.word && item.coreMeaning) {
        this.heroWord = { word: item.word, meaning: item.coreMeaning }
      }
    } catch {
      // Keep fallback title.
    } finally {
      this.heroLoading = false
    }
  }

  private async refreshHeroWord() {
    if (this.heroOut || this.heroLoading) return
    this.heroOut = true
    await new Promise<void>((resolve) => setTimeout(resolve, 230))

    const state = appStore.getState()
    const currentWordbook = state.wordbook.list.find((wordbook) => wordbook.current)
    const groupSize = state.settings.data?.groupSize ?? 20
    if (currentWordbook && currentWordbook.totalWords > 0 && state.auth.token) {
      try {
        const totalLists = Math.max(1, Math.ceil(currentWordbook.totalWords / groupSize))
        const listNo = Math.floor(Math.random() * totalLists) + 1
        const response = await api.words.group(listNo, currentWordbook.id)
        const item = response.items[Math.floor(Math.random() * response.items.length)]
        if (item?.word && item.coreMeaning) {
          this.heroWord = { word: item.word, meaning: item.coreMeaning }
        }
      } catch {
        // Keep previous hero word.
      }
    }

    await new Promise<void>((resolve) => requestAnimationFrame(() => requestAnimationFrame(() => resolve())))
    this.heroOut = false
  }

  private renderHero() {
    if (!this.auth.token) {
      return html`<div class="home-hero-word">FSRS Vocab</div>`
    }

    if (this.heroLoading) {
      return html`
        <div class="home-hero-shimmer"></div>
        <div class="home-hero-shimmer home-hero-shimmer--sm"></div>
      `
    }

    if (this.heroWord) {
      return html`
        <button
          type="button"
          class="home-hero-btn${this.heroOut ? ' home-hero-btn--out' : ''}"
          @click=${() => void this.refreshHeroWord()}
          aria-label="换一个单词"
          title="点击换词"
        >
          <div class="home-hero-word">${this.heroWord.word}</div>
          <div class="home-hero-meaning">${this.heroWord.meaning}</div>
        </button>
      `
    }

    return html`<div class="home-hero-word">FSRS Vocab</div>`
  }

  private computeStreak() {
    if (!this.heatmap.length) return 0

    const dateToCount = new Map(this.heatmap.map((point) => [point.statDate, point.totalDone]))
    let streak = 0
    const today = new Date()

    for (let index = 0; index < 365; index += 1) {
      const date = new Date(today)
      date.setDate(today.getDate() - index)
      const key = date.toISOString().slice(0, 10)
      if ((dateToCount.get(key) ?? 0) > 0) streak += 1
      else break
    }

    return streak
  }

  private openAuth() {
    document.dispatchEvent(
      new CustomEvent('open-auth-modal', {
        bubbles: true,
        composed: true,
        detail: { panel: 'login' }
      })
    )
  }

  private async start(type: 'NEW' | 'REVIEW') {
    if (this.pendingStart) return

    if (!this.auth.token) {
      this.openAuth()
      return
    }

    const dueCount = this.summary?.dueCount ?? 0
    const newAvailableCount = this.summary?.newAvailableCount ?? 0
    const hasActiveNewGroup = this.summary?.hasActiveGroup && this.summary.activeGroupType === 'NEW'
    const hasActiveReviewGroup = this.summary?.hasActiveGroup && this.summary.activeGroupType === 'REVIEW'

    if (type === 'REVIEW' && dueCount <= 0 && !hasActiveReviewGroup) {
      actions.addToast('当前没有到期复习，可以稍后再来或先学新词', 'error')
      return
    }

    if (type === 'NEW' && newAvailableCount <= 0 && !hasActiveNewGroup) {
      actions.addToast('当前词书没有可学习的新词，可以切换词书或稍后再来', 'error')
      return
    }

    if (!wsClient.isConnected()) {
      const connected = await wsClient.ensureConnected(this.auth.token, 4000)
      if (!connected) {
        const lastError = appStore.getState().ws.lastError
        const hint =
          lastError === 'STOMP_ERROR'
            ? 'STOMP 认证失败或服务端异常'
            : lastError === 'SOCKET_ERROR'
              ? '网络错误'
              : lastError === 'SOCKET_CLOSE'
                ? '连接被关闭'
                : ''
        actions.addToast(`WebSocket 未连接，无法开始学习${hint ? `（${hint}）` : ''}`, 'error')
        return
      }
    }

    if (
      type === 'NEW' &&
      (this.summary?.dueCount ?? 0) > 0 &&
      this.settings?.allowSkipReview === 0 &&
      !hasActiveNewGroup
    ) {
      actions.showModal(
        '请先完成复习',
        '当前有到期复习未完成，建议先完成复习再学新词。',
        [
          {
            label: '去复习',
            variant: 'primary',
            action: () => {
              actions.closeModal()
              void this.start('REVIEW')
            }
          },
          {
            label: '取消',
            variant: 'ghost',
            action: () => actions.closeModal()
          }
        ],
        true
      )
      return
    }

    await this.doStart(type)
  }

  private async doStart(type: 'NEW' | 'REVIEW') {
    const learnMode = this.settings?.learnMode === 'A4' ? 'A4' : 'CARD'
    const targetPath = learnMode === 'A4' ? `/study/a4?type=${type}` : `/study/card?type=${type}`
    actions.setPendingStart(true)
    this.startingType = type

    try {
      await wsClient.sendStudyStart(type === 'NEW' ? 'STUDY_START_NEW' : 'STUDY_START_REVIEW')
      actions.setStudyMode(type)
      actions.setRouteTransition(type === 'NEW' ? 'learn' : 'review')
      navigate(targetPath)
    } catch (error: unknown) {
      const code = (error as { errorCode?: string | number })?.errorCode
      if (String(code) === '43003') {
        actions.addToast('必须先复习：当前存在到期复习，请先完成复习', 'error')
      } else if (String(code) === '43004') {
        actions.addToast('当前词书没有可学习的新词，可以切换词书或稍后再来', 'error')
      } else if (String(code) === '43005') {
        actions.addToast('当前没有到期复习，可以稍后再来或先学新词', 'error')
      } else {
        actions.addToast('启动学习失败，请稍后重试', 'error')
      }
    } finally {
      actions.setPendingStart(false)
      this.startingType = null
    }
  }

  render() {
    const streak = this.computeStreak()
    const groupSize = this.settings?.groupSize ?? 20
    const dueCount = this.summary?.dueCount ?? 0
    const learnLabel = this.startingType === 'NEW' ? '准备中' : 'Learn'
    const reviewLabel = this.startingType === 'REVIEW' ? '准备中' : 'Review'
    const avatarLetter = (this.auth.profile?.nickname?.[0] ?? this.auth.profile?.email?.[0] ?? '?').toUpperCase()
    const loggedIn = !!this.auth.token

    return html`
      <section class="home-bg">
        <div class="home-top-right">
          ${loggedIn
            ? html`
                <button
                  type="button"
                  class="home-avatar-btn"
                  @click=${() => navigate('/account')}
                  aria-label="账户"
                >
                  ${avatarLetter}
                </button>
              `
            : html`
                <button
                  type="button"
                  class="home-login-btn-mobile"
                  @click=${() => this.openAuth()}
                  aria-label="登录"
                >
                  登录
                </button>
              `}
        </div>

        <div class="home-center">
          ${this.renderHero()}

          <div class="home-overview">
            <div class="home-overview-item">
              <span class="home-overview-num home-overview-num--new">${this.today?.newDone ?? 0}</span>
              <span class="home-overview-label">新背</span>
            </div>
            <div class="home-overview-divider"></div>
            <div class="home-overview-item">
              <span class="home-overview-num home-overview-num--review">${this.today?.reviewDone ?? 0}</span>
              <span class="home-overview-label">复习</span>
            </div>
            <div class="home-overview-divider"></div>
            <div class="home-overview-item">
              <span class="home-overview-num home-overview-num--streak">${streak}</span>
              <span class="home-overview-label">连续</span>
            </div>
          </div>
        </div>

        <div class="home-action-card">
          <button
            type="button"
            class="home-action-btn home-action-btn--learn"
            @click=${() => void this.start('NEW')}
            ?disabled=${this.pendingStart}
          >
            <span class="home-action-btn-label">${learnLabel}</span>
            <span class="home-action-btn-num">${groupSize}</span>
          </button>
          <button
            type="button"
            class="home-action-btn home-action-btn--review"
            @click=${() => void this.start('REVIEW')}
            ?disabled=${this.pendingStart}
          >
            <span class="home-action-btn-label">${reviewLabel}</span>
            <span class="home-action-btn-num">${dueCount}</span>
          </button>
        </div>

        <div class="home-dock">
          <button
            type="button"
            class="home-dock-btn"
            @click=${() => void this.start('NEW')}
            aria-label="开始学习新词"
            ?disabled=${this.pendingStart}
          >
            <span class="home-dock-label">${learnLabel}</span>
            <span class="home-dock-num">${groupSize}</span>
          </button>
          <div class="home-dock-divider"></div>
          <button
            type="button"
            class="home-dock-btn"
            @click=${() => void this.start('REVIEW')}
            aria-label="开始复习"
            ?disabled=${this.pendingStart}
          >
            <span class="home-dock-label">${reviewLabel}</span>
            <span class="home-dock-num">${dueCount}</span>
          </button>
        </div>
      </section>
    `
  }
}
