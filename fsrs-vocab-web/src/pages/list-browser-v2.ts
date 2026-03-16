import { LitElement, html } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import '../components/app-header'
import '../styles/list-browser.css'
import { appStore } from '../state/store'
import { api } from '../services/api'
import { actions } from '../state/actions'
import { pickAudioByPreference, playAudio } from '../utils/audio'
import type { WordDetailResp, WordListItemResp, WordListSort, WordSearchView } from '../types'
import { buildCompatWordSearch } from '../utils/word-search'

type CatalogView = 'ALL' | 'NEW' | 'LEARNING' | 'REVIEW'
type FocusedView = Extract<WordSearchView, 'LEARNING' | 'REVIEW'>

const VIEW_META: Record<CatalogView, { title: string; description: string }> = {
  ALL: {
    title: '全部单词',
    description: '按词书顺序浏览当前词书里的全部内容。'
  },
  NEW: {
    title: '未学习单词',
    description: '只看还没有进入第一次学习的单词。'
  },
  LEARNING: {
    title: '学习中单词',
    description: '只看仍在学习或重新学习阶段、尚未稳定掌握的单词。'
  },
  REVIEW: {
    title: '已掌握单词',
    description: '查看已经进入稳定复习阶段、由 FSRS 判定已掌握的单词。'
  }
}

const FILTER_LABELS: Record<CatalogView, string> = {
  ALL: '全部',
  NEW: '未学习',
  LEARNING: '学习中',
  REVIEW: '已掌握'
}

const FOCUSED_META = {
  LEARNING: {
    title: '学习中单词',
    description: '只显示仍在学习或重新学习阶段、尚未稳定掌握的单词。'
  },
  REVIEW: {
    title: '已掌握单词',
    description: '只显示已经进入稳定复习阶段、由 FSRS 判定已掌握的单词。'
  }
}

const SORT_LABELS: Record<WordListSort, string> = {
  SEQUENCE: '词书顺序',
  RETENTION: '熟练度',
  DUE_AT: '快要遗忘'
}

const FOCUSED_SORT_OPTIONS: WordListSort[] = ['SEQUENCE', 'RETENTION', 'DUE_AT']
const LAST_VIEW_STORAGE_KEY = 'fsrs.list.last-view'
const LAST_LEARNING_SORT_STORAGE_KEY = 'fsrs.list.last-learning-sort'
const LAST_REVIEW_SORT_STORAGE_KEY = 'fsrs.list.last-review-sort'

const normalizeCatalogView = (value: string | null): CatalogView => {
  const next = (value ?? 'ALL').trim().toUpperCase()
  if (next === 'NEW') return 'NEW'
  if (next === 'LEARNING') return 'LEARNING'
  if (next === 'REVIEW') return 'REVIEW'
  return 'ALL'
}

const normalizeSort = (value: string | null): WordListSort => {
  const next = (value ?? 'SEQUENCE').trim().toUpperCase()
  if (next === 'RETENTION') return 'RETENTION'
  if (next === 'DUE_AT') return 'DUE_AT'
  return 'SEQUENCE'
}

@customElement('page-list')
export class PageListBrowserV2 extends LitElement {
  @state() private items: WordListItemResp[] = []
  @state() private pageMode: 'CATALOG' | 'FOCUSED' = 'CATALOG'
  @state() private activeView: CatalogView = 'ALL'
  @state() private sort: WordListSort = 'SEQUENCE'
  @state() private page = 1
  @state() private totalPages = 1
  @state() private totalWords = 0
  @state() private hideWord = false
  @state() private hideMeaning = false
  @state() private filterText = ''
  @state() private loading = false
  @state() private revealedWord = new Set<number>()
  @state() private revealedMeaning = new Set<number>()
  @state() private compactLayout = window.matchMedia('(max-width: 767px)').matches
  @state() private expandedWordId: number | null = null
  @state() private loadingDetailWordId: number | null = null
  @state() private settings = appStore.getState().settings.data
  @state() private wordbooks = appStore.getState().wordbook.list
  @state() private routeQuery = appStore.getState().ui.route?.query ?? new URLSearchParams(window.location.search)
  @state() private initialized = false
  private lastWordbookId: number | null = null
  private lastRouteKey = ''
  private requestToken = 0
  private unsubscribe?: () => void
  private compactLayoutQuery = window.matchMedia('(max-width: 767px)')
  private detailCache = new Map<number, WordDetailResp>()

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.settings = state.settings.data
      this.wordbooks = state.wordbook.list
      this.routeQuery = state.ui.route?.query ?? new URLSearchParams(window.location.search)
      if (!this.initialized) {
        this.hideWord = (state.settings.data?.listHideWordDefault ?? 0) === 1
        this.hideMeaning = (state.settings.data?.listHideMeaningDefault ?? 0) === 1
        this.initialized = true
      }
    })
    this.lastWordbookId = this.currentWordbookId
    this.lastRouteKey = this.routeQuery.toString()
    this.compactLayoutQuery.addEventListener('change', this.handleCompactLayoutChange)
    this.syncRouteState()
    void this.loadWords()
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    this.compactLayoutQuery.removeEventListener('change', this.handleCompactLayoutChange)
    super.disconnectedCallback()
  }

  updated() {
    const nextRouteKey = this.routeQuery.toString()
    if (nextRouteKey !== this.lastRouteKey) {
      this.lastRouteKey = nextRouteKey
      const changed = this.syncRouteState()
      if (changed) {
        void this.loadWords()
        return
      }
    }

    const nextWordbookId = this.currentWordbookId
    if (nextWordbookId !== this.lastWordbookId) {
      this.lastWordbookId = nextWordbookId
      this.page = 1
      this.revealedWord = new Set()
      this.revealedMeaning = new Set()
      void this.loadWords()
    }
  }

  private get currentWordbookId() {
    return this.settings?.currentWordbookId ?? this.wordbooks.find((wordbook) => wordbook.current)?.id ?? null
  }

  private get currentWordbook() {
    return this.wordbooks.find((wordbook) => wordbook.id === this.currentWordbookId) ?? null
  }

  private get requestedView(): WordSearchView {
    return this.activeView
  }

  private get focusedView() {
    return this.activeView === 'LEARNING' || this.activeView === 'REVIEW' ? this.activeView : 'LEARNING'
  }

  private responseMatchesFocusedView(view: FocusedView, items: WordListItemResp[]) {
    if (view === 'LEARNING') {
      return items.every((item) => item.userStatus === 'LEARNING' || item.userStatus === 'RELEARNING')
    }
    return items.every((item) => item.userStatus === 'REVIEW')
  }

  private readRememberedView(): CatalogView {
    try {
      return normalizeCatalogView(localStorage.getItem(LAST_VIEW_STORAGE_KEY))
    } catch {
      return 'ALL'
    }
  }

  private rememberView(view: CatalogView) {
    try {
      localStorage.setItem(LAST_VIEW_STORAGE_KEY, view)
    } catch {
      // Ignore storage failures and keep the in-memory state.
    }
  }

  private readRememberedFocusedSort(view: 'LEARNING' | 'REVIEW'): WordListSort {
    const storageKey = view === 'REVIEW' ? LAST_REVIEW_SORT_STORAGE_KEY : LAST_LEARNING_SORT_STORAGE_KEY
    try {
      return normalizeSort(localStorage.getItem(storageKey))
    } catch {
      return 'SEQUENCE'
    }
  }

  private rememberFocusedSort(view: 'LEARNING' | 'REVIEW', sort: WordListSort) {
    const storageKey = view === 'REVIEW' ? LAST_REVIEW_SORT_STORAGE_KEY : LAST_LEARNING_SORT_STORAGE_KEY
    try {
      localStorage.setItem(storageKey, sort)
    } catch {
      // Ignore storage failures and keep the in-memory state.
    }
  }

  private syncRouteState() {
    const routeView = this.routeQuery.has('view')
      ? normalizeCatalogView(this.routeQuery.get('view'))
      : this.readRememberedView()
    const nextFocusedView: 'LEARNING' | 'REVIEW' = routeView === 'REVIEW' ? 'REVIEW' : 'LEARNING'
    const nextMode = routeView === 'LEARNING' || routeView === 'REVIEW' ? 'FOCUSED' : 'CATALOG'
    const nextActiveView = nextMode === 'FOCUSED' ? routeView : routeView
    const nextSort = nextMode === 'FOCUSED'
      ? this.routeQuery.has('sort')
        ? normalizeSort(this.routeQuery.get('sort'))
        : this.readRememberedFocusedSort(nextFocusedView)
      : 'SEQUENCE'
    const changed =
      nextMode !== this.pageMode ||
      nextActiveView !== this.activeView ||
      (nextMode === 'FOCUSED' ? nextSort !== this.sort : this.sort !== 'SEQUENCE')

    this.rememberView(nextActiveView)
    if (nextMode === 'FOCUSED') {
      this.rememberFocusedSort(nextFocusedView, nextSort)
    }

    if (!changed) return false

    this.pageMode = nextMode
    this.activeView = nextActiveView
    this.sort = nextMode === 'FOCUSED' ? nextSort : 'SEQUENCE'
    this.page = 1
    this.filterText = ''
    this.revealedWord = new Set()
    this.revealedMeaning = new Set()
    return true
  }

  private async loadWords() {
    const wordbookId = this.currentWordbookId
    if (!wordbookId) {
      this.items = []
      this.totalWords = 0
      this.totalPages = 1
      this.expandedWordId = null
      this.loadingDetailWordId = null
      return
    }

    const requestId = ++this.requestToken
    this.loading = true
    try {
      const pageSize = this.settings?.listPageSize ?? 50
      const requestedView = this.requestedView
      const requestedSort = this.pageMode === 'FOCUSED' ? this.sort : 'SEQUENCE'

      let resp = await api.words.search({
        wordbookId,
        view: requestedView,
        sort: requestedSort,
        page: this.page,
        pageSize
      })
      if (requestId !== this.requestToken) return

      if (requestedView === 'LEARNING' || requestedView === 'REVIEW') {
        const focusedView = requestedView as FocusedView
        if (
          resp.view !== requestedView ||
          !this.responseMatchesFocusedView(focusedView, resp.items)
        ) {
          resp = await buildCompatWordSearch(wordbookId, focusedView, requestedSort, this.page, pageSize)
          if (requestId !== this.requestToken) return
        }
      }

      if (resp.totalPages > 0 && this.page > resp.totalPages) {
        this.page = Number(resp.totalPages)
        void this.loadWords()
        return
      }

      this.items = resp.items
      this.totalWords = resp.totalWords
      this.totalPages = Math.max(Number(resp.totalPages), 1)
      if (this.pageMode === 'FOCUSED') {
        this.sort = resp.sort
        this.rememberFocusedSort(this.focusedView, resp.sort)
      }
      this.expandedWordId = null
      this.loadingDetailWordId = null
      this.revealedWord = new Set()
      this.revealedMeaning = new Set()
    } catch {
      if (requestId !== this.requestToken) return
      actions.addToast('列表加载失败', 'error')
      this.items = []
      this.totalWords = 0
      this.totalPages = 1
    } finally {
      if (requestId === this.requestToken) {
        this.loading = false
      }
    }
  }

  private changePage(delta: number) {
    const nextPage = this.page + delta
    if (nextPage < 1 || nextPage > this.totalPages) return
    this.page = nextPage
    void this.loadWords()
  }

  private setSort(sort: WordListSort) {
    if (sort === this.sort) return
    this.sort = sort
    this.rememberView(this.focusedView)
    this.rememberFocusedSort(this.focusedView, sort)
    this.page = 1
    this.revealedWord = new Set()
    this.revealedMeaning = new Set()
    void this.loadWords()
  }

  private setCatalogView(view: CatalogView) {
    if (view === this.activeView) return
    this.activeView = view
    this.rememberView(view)
    this.page = 1
    this.filterText = ''
    this.revealedWord = new Set()
    this.revealedMeaning = new Set()
    void this.loadWords()
  }

  private filteredItems(): WordListItemResp[] {
    const keyword = this.filterText.trim().toLowerCase()
    if (!keyword) return this.items

    return this.items.filter(
      (item) =>
        item.word.toLowerCase().includes(keyword) ||
        item.coreMeaning.toLowerCase().includes(keyword)
    )
  }

  private toggleReveal(wordId: number, type: 'word' | 'meaning') {
    if (type === 'word') {
      this.revealedWord = new Set(this.revealedWord).add(wordId)
    } else {
      this.revealedMeaning = new Set(this.revealedMeaning).add(wordId)
    }
    this.requestUpdate()
  }

  private getAudio(item: WordListItemResp) {
    return pickAudioByPreference(this.settings?.voicePreference ?? 'US', item)
  }

  private statusDotColor(status: string) {
    if (status === 'SUSPENDED') return 'var(--c-success)'
    if (status === 'REVIEW') return 'var(--c-primary)'
    if (status === 'LEARNING' || status === 'RELEARNING') return 'var(--c-gold)'
    return 'var(--c-text-3)'
  }

  private handleCompactLayoutChange = (event: MediaQueryListEvent) => {
    this.compactLayout = event.matches
    if (!event.matches) {
      this.expandedWordId = null
      this.loadingDetailWordId = null
    }
  }

  private parseMeaningRows(text?: string | null) {
    const source = text?.trim()
    if (!source) return [{ pos: null, text: '暂无释义' }]

    const normalized = source.replace(/\s+/g, ' ').trim()
    const posPattern = /(v\.t\.|v\.i\.|vt\.|vi\.|v\.|n\.|adj\.|adv\.|prep\.|conj\.|int\.|pron\.|abbr\.|aux\.|modal\.)\s*/gi
    const matches = Array.from(normalized.matchAll(posPattern))

    if (matches.length === 0) {
      const rows = normalized
        .split(/[；;]\s*/)
        .map((item) => item.trim())
        .filter(Boolean)
        .map((item) => ({ pos: null, text: item }))
      return rows.length > 0 ? rows : [{ pos: null, text: normalized }]
    }

    const rows: Array<{ pos: string | null; text: string }> = []
    for (let index = 0; index < matches.length; index += 1) {
      const current = matches[index]
      const next = matches[index + 1]
      const start = (current.index ?? 0) + current[0].length
      const end = next?.index ?? normalized.length
      const body = normalized
        .slice(start, end)
        .trim()
        .replace(/^[，、,；;]+|[，、,；;]+$/g, '')
      if (body) {
        rows.push({ pos: current[1], text: body })
      }
    }

    return rows.length > 0 ? rows : [{ pos: null, text: normalized }]
  }

  private hasChinese(text?: string | null) {
    return Boolean(text && /[\u4e00-\u9fff]/.test(text))
  }

  private getExpandedMeaningRows(item: WordListItemResp) {
    const detail = this.detailCache.get(item.wordId)
    const candidates = [detail?.examMeaning, detail?.fullMeaning, detail?.coreMeaning, item.coreMeaning]
    const meaning = candidates.find((candidate) => this.hasChinese(candidate))
      ?? candidates.find((candidate) => candidate?.trim())
      ?? '暂无释义'
    return this.parseMeaningRows(meaning)
  }

  private async toggleMobileRow(item: WordListItemResp, options?: { playAudio?: boolean }) {
    if (options?.playAudio) {
      const audio = this.getAudio(item)
      void playAudio(audio, item.word, this.settings?.voicePreference ?? 'US')
    }

    if (!this.compactLayout) {
      return
    }

    if (this.expandedWordId === item.wordId) {
      this.expandedWordId = null
      return
    }

    this.expandedWordId = item.wordId
    this.loadingDetailWordId = this.detailCache.has(item.wordId) ? null : item.wordId

    if (this.detailCache.has(item.wordId)) {
      return
    }

    try {
      const detail = await api.words.detail(item.wordId)
      if (this.detailCache.size >= 200) {
        const oldest = this.detailCache.keys().next().value
        if (oldest !== undefined) this.detailCache.delete(oldest)
      }
      this.detailCache.set(item.wordId, detail)
      this.requestUpdate()
    } catch {
      actions.addToast('加载单词完整释义失败', 'error')
    } finally {
      if (this.loadingDetailWordId === item.wordId) {
        this.loadingDetailWordId = null
      }
    }
  }

  private renderRow(item: WordListItemResp) {
    const hideWord = this.hideWord && !this.revealedWord.has(item.wordId)
    const hideMeaning = this.hideMeaning && !this.revealedMeaning.has(item.wordId)
    const dotColor = this.statusDotColor(item.userStatus)
    const rowRevealable = hideWord || hideMeaning
    const isExpanded = this.compactLayout && this.expandedWordId === item.wordId
    const meaningRows = isExpanded ? this.getExpandedMeaningRows(item) : []

    return html`
      <article class="list-browser-row-card ${rowRevealable ? 'is-masked' : ''} ${isExpanded ? 'is-expanded' : ''}">
        <div
          class="list-browser-row"
          @click=${() => {
            if (hideWord) this.toggleReveal(item.wordId, 'word')
            if (hideMeaning && !this.compactLayout) this.toggleReveal(item.wordId, 'meaning')
            void this.toggleMobileRow(item)
          }}
        >
          <span class="list-browser-seq">${item.seqNo}</span>
          <span class="list-browser-word-wrap">
            <span class="list-browser-word-stack">
              <button
                type="button"
                class="list-browser-word ${hideWord ? 'is-hidden' : ''}"
                @click=${(event: Event) => {
                  event.stopPropagation()
                  if (hideWord) {
                    this.toggleReveal(item.wordId, 'word')
                  }
                  void this.toggleMobileRow(item, { playAudio: true })
                }}
              >
                ${hideWord
                  ? html`<span class="list-browser-mask-bar list-browser-mask-bar--word" aria-hidden="true"></span>`
                  : item.word}
              </button>
            </span>
          </span>
          <span class="list-browser-dot" style="background:${dotColor}"></span>
          <span
            class="list-browser-meaning ${hideMeaning ? 'is-hidden' : ''}"
            @click=${(event: Event) => {
              event.stopPropagation()
              if (hideMeaning && !this.compactLayout) this.toggleReveal(item.wordId, 'meaning')
            }}
          >
            ${hideMeaning
              ? html`<span class="list-browser-mask-bar list-browser-mask-bar--meaning" aria-hidden="true"></span>`
              : item.coreMeaning}
          </span>
        </div>
        ${this.compactLayout
          ? html`
              <div class="list-browser-row-details ${isExpanded ? 'is-open' : ''}">
                ${this.loadingDetailWordId === item.wordId
                  ? html`<div class="list-browser-row-details-loading">正在加载完整释义...</div>`
                  : meaningRows.map((row) => html`
                      <div class="list-browser-meaning-row">
                        ${row.pos ? html`<span class="list-browser-meaning-pos">${row.pos}</span>` : null}
                        <span class="list-browser-meaning-text">${row.text}</span>
                      </div>
                    `)}
              </div>
            `
          : null}
      </article>
    `
  }

  render() {
    const currentWordbook = this.currentWordbook
    const meta = this.pageMode === 'FOCUSED' ? FOCUSED_META[this.focusedView] : VIEW_META[this.activeView]
    const filteredItems = this.filteredItems()
    const emptyMessage =
      this.items.length === 0 ? '当前视图暂时没有单词。' : '当前页没有匹配的单词或释义。'

    return html`
      <div class="list-browser-page">
        <app-header title="单词列表" back-href="/my-content"></app-header>

        <section class="list-browser-shell">
          <section class="list-browser-hero">
            <div class="list-browser-copy">
              <h1>${meta.title}</h1>
              <p>${meta.description}</p>
            </div>
            <div class="list-browser-summary">
              <span class="list-browser-summary-label">当前词书</span>
              <strong>${currentWordbook?.name ?? '未选择词书'}</strong>
              <span class="list-browser-summary-foot">共 ${this.totalWords} 个单词</span>
            </div>
          </section>

          <section class="list-browser-toolbar">
            <div class="list-browser-search-wrap">
              <svg
                class="list-browser-search-icon"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
              >
                <circle cx="11" cy="11" r="8"></circle>
                <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
              </svg>
              <input
                class="list-browser-search"
                type="search"
                placeholder="筛选当前页的单词或释义"
                .value=${this.filterText}
                @input=${(event: Event) => {
                  this.filterText = (event.target as HTMLInputElement).value
                }}
              />
            </div>

            <div class="list-browser-toolbar-row">
              ${this.pageMode === 'FOCUSED'
                ? html`
                    <div class="list-browser-tabs" role="tablist" aria-label="展示顺序">
                      ${FOCUSED_SORT_OPTIONS.map((option) => html`
                        <button
                          type="button"
                          class="list-browser-tab ${this.sort === option ? 'is-active' : ''}"
                          role="tab"
                          aria-selected=${this.sort === option}
                          @click=${() => this.setSort(option)}
                        >
                          ${SORT_LABELS[option]}
                        </button>
                      `)}
                    </div>
                  `
                : html`
                    <div class="list-browser-tabs" role="tablist" aria-label="列表视图">
                      ${(['ALL', 'NEW', 'LEARNING', 'REVIEW'] as CatalogView[]).map((view) => html`
                        <button
                          type="button"
                          class="list-browser-tab ${this.activeView === view ? 'is-active' : ''}"
                          role="tab"
                          aria-selected=${this.activeView === view}
                          @click=${() => this.setCatalogView(view)}
                        >
                          ${FILTER_LABELS[view]}
                        </button>
                      `)}
                    </div>
                  `}

              ${this.compactLayout
                ? null
                : html`
                    <div class="list-browser-tabs list-browser-tabs--compact" aria-label="显示切换">
                      <button
                        type="button"
                        class="list-browser-tab ${this.hideWord ? '' : 'is-active'}"
                        @click=${() => {
                          this.hideWord = !this.hideWord
                        }}
                      >
                        ${this.hideWord ? '显示英文' : '隐藏英文'}
                      </button>
                      <button
                        type="button"
                        class="list-browser-tab ${this.hideMeaning ? '' : 'is-active'}"
                        @click=${() => {
                          this.hideMeaning = !this.hideMeaning
                        }}
                      >
                        ${this.hideMeaning ? '显示释义' : '隐藏释义'}
                      </button>
                    </div>
                  `}
            </div>
          </section>

          <section class="list-browser-card">
            <div class="list-browser-table-scroll">
              <div class="list-browser-grid-head" aria-hidden="true">
                <span class="list-browser-head-cell list-browser-head-cell--seq">序号</span>
                <span class="list-browser-head-cell list-browser-head-cell--word">单词</span>
                <span class="list-browser-head-cell list-browser-head-cell--state">状态</span>
                <span class="list-browser-head-cell list-browser-head-cell--meaning">释义</span>
              </div>

              <div class="list-browser-rows">
                ${filteredItems.length
                  ? filteredItems.map((item) => this.renderRow(item))
                  : html`
                      <div class="list-browser-empty">
                        <strong>${this.loading ? '正在加载...' : '暂无结果'}</strong>
                        <p>${this.loading ? '正在同步当前词书的数据。' : emptyMessage}</p>
                      </div>
                    `}
              </div>
            </div>

            <div class="list-browser-footer">
              <span class="list-browser-footer-meta">
                ${this.pageMode === 'FOCUSED'
                  ? `按 ${SORT_LABELS[this.sort]} 排列`
                  : `当前视图：${FILTER_LABELS[this.activeView]}`}
              </span>
              <div class="list-browser-footer-actions">
                <button
                  type="button"
                  class="list-browser-nav-pill"
                  ?disabled=${this.page <= 1}
                  @click=${() => this.changePage(-1)}
                >
                  上一页
                </button>
                <span class="list-browser-page-pill">第 ${this.page} / ${this.totalPages} 页</span>
                <button
                  type="button"
                  class="list-browser-nav-pill"
                  ?disabled=${this.page >= this.totalPages}
                  @click=${() => this.changePage(1)}
                >
                  下一页
                </button>
              </div>
            </div>
          </section>
        </section>
      </div>
    `
  }
}
