import { LitElement, html } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import { appStore } from '../state/store'
import { actions } from '../state/actions'
import { api } from '../services/api'
import { wsClient } from '../services/ws-client'
import { refreshDashboardStatsRest } from '../state/dashboard-sync'
import { pickAudioByAccent, pickAudioByPreference, playAudio } from '../utils/audio'
import { iconArrowLeft } from '../utils/icons'
import type { StudyGroupItemResp, WordDetailResp } from '../types'
import { navigate } from '../router'
import { loadAuth } from '../utils/storage'

@customElement('page-study-card')
export class PageStudyCard extends LitElement {
  private static readonly COMPACT_CARD_LAYOUT_QUERY = [
    '(max-width: 1024px)',
    '((max-width: 1180px) and (pointer: coarse))',
    '((max-width: 1366px) and (max-height: 900px) and (orientation: portrait))',
    '((max-height: 820px) and (orientation: landscape) and (pointer: coarse))'
  ].join(', ')

  @state() private group = appStore.getState().study.group
  @state() private settings = appStore.getState().settings.data
  @state() private detail: WordDetailResp | null = null
  @state() private pending = appStore.getState().study.pendingGrade
  @state() private startTs = Date.now()
  @state() private lastGrade = appStore.getState().study.lastGrade
  @state() private currentWordId: number | null = null
  @state() private _restoring = false
  @state() private _tab: string = 'collocation'
  @state() private _examplesExpanded = false
  @state() private _isMobileCardLayout =
    typeof window !== 'undefined'
      ? window.matchMedia(PageStudyCard.COMPACT_CARD_LAYOUT_QUERY).matches
      : false
  private unsubscribe?: () => void
  private readonly mobileMediaQuery =
    typeof window !== 'undefined'
      ? window.matchMedia(PageStudyCard.COMPACT_CARD_LAYOUT_QUERY)
      : null
  private readonly handleMobileLayoutChange = (event: MediaQueryListEvent) => {
    this._isMobileCardLayout = event.matches
  }
  @state() private _revealedCtx: Set<number> = new Set()  // 已展开答案的题目索引
  private _ro?: ResizeObserver             // 监听 study-body 尺寸变化以重新计算 --gap-r
  private _layoutRaf = 0                   // rAF 句柄：防止多帧并发堆叠
  private autoPlayedWordId: number | null = null
  // 入场动效 class：在 connectedCallback 时固定，不跟随后续 transition 变化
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
    this.mobileMediaQuery?.addEventListener('change', this.handleMobileLayoutChange)
    this.unsubscribe = appStore.subscribe((s) => {
      const newGroup = s.study.group
      const groupChanged = newGroup !== this.group
      this.group = newGroup
      this.settings = s.settings.data
      this.pending = s.study.pendingGrade
      this.lastGrade = s.study.lastGrade
      const nextId = newGroup?.nextItem?.wordId ?? null
      if (nextId && nextId !== this.currentWordId) {
        this.currentWordId = nextId
        this.autoPlayedWordId = null
        this._tab = 'collocation'
        this._revealedCtx = new Set()
        this._examplesExpanded = false
        void this.loadDetail()
      } else if (!nextId) {
        this.currentWordId = null
        this.detail = null
        this._revealedCtx = new Set()
        this._examplesExpanded = false
      }
      if (groupChanged) this.requestUpdate()
    })
    this.currentWordId = this.nextItem?.wordId ?? null
    void this.loadDetail()
    // Restore study session: handles both normal navigation (WS already connected)
    // and page refresh (WS not yet connected — wait for initApp to finish)
    void this._restoreStudySession()
    window.addEventListener('keydown', this.onKeydown)
  }

  /** Ensure WS is connected then send STUDY_SYNC to restore state after refresh */
  private async _restoreStudySession() {
    if (this.group) return  // already have data
    const token = appStore.getState().auth.token || loadAuth().token
    if (!token) return

    const type = (
      new URLSearchParams(window.location.search).get('type') ||
      appStore.getState().study.mode ||
      null
    ) as 'NEW' | 'REVIEW' | null

    // WS already connected (normal navigation) — just sync, no flicker needed
    if (wsClient.isConnected()) {
      try { await wsClient.sendStudySync(type) } catch {}
      return
    }

    // Page refresh: WS not yet connected — show skeleton while waiting
    this._restoring = true
    try {
      const connected = await wsClient.ensureConnected(token, 8000)
      if (!connected || this.group) return
      await wsClient.sendStudySync(type)
    } catch (e) {
      console.warn('[study-card] restore sync failed', e)
    } finally {
      this._restoring = false
    }
  }

  disconnectedCallback() {
    this.mobileMediaQuery?.removeEventListener('change', this.handleMobileLayoutChange)
    this.unsubscribe?.()
    this.unsubscribe = undefined
    if (this._layoutRaf) { cancelAnimationFrame(this._layoutRaf); this._layoutRaf = 0 }
    this._ro?.disconnect()
    this._ro = undefined
    window.removeEventListener('keydown', this.onKeydown)
    super.disconnectedCallback()
  }

  private get nextItem(): StudyGroupItemResp | null {
    return this.group?.nextItem ?? null
  }

  /**
   * 每次渲染完成后根据变化类型分派布局计算：
   *   - 仅 _tab 变化（切换卡片三内容）→ _checkLayoutCard3()：只更新 --gap-r-3，卡片一二完全不动
   *   - 其余变化（新单词/详情加载/答案揭示/初始渲染）→ _checkLayout()：全量重算
   */
  protected updated(changedProps: Map<PropertyKey, unknown>) {
    if (!this._ro) {
      const body = this.querySelector('.study-body')
      if (body) {
        this._ro = new ResizeObserver(() => this._checkLayout())
        this._ro.observe(body)
      }
    }
    // 切换 Tab 时只判断卡三是否溢出，不重算全局间距（卡一二完全静止）
    if (changedProps.size === 1 && changedProps.has('_tab')) {
      this._checkLayoutCard3()
    } else {
      this._checkLayout()
    }
  }

  // ─────────────────────────────────────────────────────────────────────────────
  // 布局核心：统一 --gap-r，正确测量，上限 1.0
  //
  // 防抖动四项措施（修复剧烈抽搐 bug）：
  //   1. _layoutRaf 单帧合并：同一帧内多次调用只执行一次
  //   2. 测量期间 overflow-y:hidden：防止滚动条宽度变化触发 ResizeObserver 反馈死循环
  //   3. 测量期间 transition:none：防止 0/1 探针值被浏览器 CSS transition 播放出来（肉眼可见的抽搐）
  //   4. epsilon guard：ratio 变化 < 0.001 时不写入，防止浮点误差驱动的微震荡
  // ─────────────────────────────────────────────────────────────────────────────

  /** 读取 body 盒模型开销（padding + 卡间 gap）纳入高度测量。 */
  private _bodyOverhead(body: HTMLElement, cardCount: number): number {
    const cs  = getComputedStyle(body)
    const pt  = parseFloat(cs.paddingTop)    || 0
    const pb  = parseFloat(cs.paddingBottom) || 0
    const gap = parseFloat(cs.gap)            || 0
    return pt + pb + gap * Math.max(0, cardCount - 1)
  }

  /** 全量布局计算（切词 / ResizeObserver / 初始渲染）。 */
  private _checkLayout() {
    // 同一帧内多次调用合并为一次
    if (this._layoutRaf) cancelAnimationFrame(this._layoutRaf)
    const body = this.querySelector<HTMLElement>('.study-body')
    if (!body) return

    this._layoutRaf = requestAnimationFrame(() => {
      this._layoutRaf = 0
      const card3 = body.querySelector<HTMLElement>(':scope > .card-secondary')

      // 测量期间禁用 transition（防止 0/1 探针被动画播出）
      // 同时隐藏溢出滚动条（防止滚动条出现/消失改变 clientWidth → 触发 ResizeObserver 死循环）
      body.style.transition = 'none'
      body.style.overflowY  = 'hidden'

      if (card3) card3.style.flexGrow = '0'
      const allCards = Array.from(body.children as HTMLCollectionOf<HTMLElement>)
      const overhead = this._bodyOverhead(body, allCards.length)

      body.style.setProperty('--gap-r',   '0')
      body.style.setProperty('--gap-r-3', '0')
      const minH = allCards.reduce((s, c) => s + c.offsetHeight, 0) + overhead

      body.style.setProperty('--gap-r',   '1')
      body.style.setProperty('--gap-r-3', '1')
      const maxH = allCards.reduce((s, c) => s + c.offsetHeight, 0) + overhead

      if (card3) card3.style.flexGrow = ''
      body.style.overflowY = ''  // 还原滚动能力

      const clientH = body.clientHeight
      const range   = maxH - minH
      const ratio   = range > 0
        ? Math.max(0, Math.min(1, (clientH - minH) / range))
        : (minH <= clientH ? 1 : 0)

      // epsilon guard：变化量 < 0.001 视为稳定，不写入，终止潜在微震荡
      const prev = parseFloat(body.style.getPropertyValue('--gap-r') || '-1')
      if (Math.abs(ratio - prev) < 0.001) return

      body.style.setProperty('--gap-r',   ratio.toFixed(3))
      body.style.setProperty('--gap-r-3', ratio.toFixed(3))
    })
  }

  /**
   * 仅 Tab 切换时调用。--gap-r 不变，卡一二完全静止。
   * 只判断卡三在当前间距下是否溢出——若溢出则触发全量重算，若不溢出则什么都不做。
   */
  private _checkLayoutCard3() {
    const body = this.querySelector<HTMLElement>('.study-body')
    if (!body) return
    const card3 = body.querySelector<HTMLElement>(':scope > .card-secondary')
    if (!card3) return
    requestAnimationFrame(() => {
      card3.style.flexGrow = '0'
      const contentH = card3.scrollHeight
      card3.style.flexGrow = ''

      const siblingH = Array.from(body.children as HTMLCollectionOf<HTMLElement>)
        .filter(c => c !== card3)
        .reduce((sum, c) => sum + c.offsetHeight, 0)
      const overhead = this._bodyOverhead(body,
        (body.children as HTMLCollectionOf<HTMLElement>).length)
      const avail3 = body.clientHeight - siblingH - overhead

      if (contentH > avail3 + 4) {
        // 新 Tab 内容撑出了可用空间 → 全量重算
        this._checkLayout()
      }
      // 内容更少或差不多 → 不动，卡一二纹丝不动
    })
  }

  private async loadDetail() {
    const wordId = this.nextItem?.wordId
    if (!wordId) return
    this.detail = null
    this.startTs = Date.now()
    try {
      this.detail = await api.words.detail(wordId)
      this._tab = this._defaultTab(this.detail)
      this.autoPlayCurrentWord(wordId, this.detail)
    } catch (e: unknown) {
      const msg = e instanceof Error ? e.message : '加载单词详情失败'
      actions.addToast(msg, 'error')
    }
  }

  private preferredAccent() {
    return this.settings?.voicePreference ?? 'US'
  }

  private async ensureCurrentDetail() {
    const wordId = this.nextItem?.wordId
    if (!wordId) return null
    if (this.detail?.wordId === wordId) {
      return this.detail
    }
    try {
      const detail = await api.words.detail(wordId)
      if (this.nextItem?.wordId === wordId) {
        this.detail = detail
      }
      return detail
    } catch {
      return this.detail
    }
  }

  private async playCurrentWord(accent?: 'US' | 'UK') {
    const detail = await this.ensureCurrentDetail()
    if (!detail) return
    const resolvedAccent = accent ?? this.preferredAccent()
    const audio = accent
      ? pickAudioByAccent(accent, detail)
      : pickAudioByPreference(this.preferredAccent(), detail)
    return playAudio(audio, detail.word, resolvedAccent)
  }

  private autoPlayCurrentWord(wordId: number, detail: WordDetailResp | null) {
    if (!detail || this.settings?.autoPlayAudio !== 1 || this.autoPlayedWordId === wordId) {
      return
    }
    const audio = pickAudioByPreference(this.preferredAccent(), detail)
    this.autoPlayedWordId = wordId
    void playAudio(audio, detail.word, this.preferredAccent())
  }

  private onKeydown = (e: KeyboardEvent) => {
    if (['1', '2', '3', '4'].includes(e.key)) {
      void this.grade(Number(e.key))
    }
  }

  private async grade(rating: number) {
    const wordId = this.nextItem?.wordId
    if (!wordId || this.pending) return
    actions.setPendingGrade(true)
    try {
      const duration = Date.now() - this.startTs
      // 下一题由 STUDY_STATE 更新 group 后，subscribe 里会触发 loadDetail
      await wsClient.sendStudyGrade({ wordId, grade: rating as 1 | 2 | 3 | 4, reviewDurationMs: duration })
      void refreshDashboardStatsRest()
    } catch {
      actions.addToast('评分失败，请重试', 'error')
      void this.loadDetail()
    } finally {
      actions.setPendingGrade(false)
    }
  }

  /** 解析"v. xxx n. xxx"格式为按词性分组的释义数组 */
  private _parseMeanings(cn?: string | null, en?: string | null): {pos: string, cn: string, en: string}[] {
    if (!cn) return []
    const POS_RE = /(v\.t\.|v\.i\.|vt\.|vi\.|v\.|n\.|adj\.|adv\.|prep\.|conj\.|int\.|pron\.|abbr\.)\s*/g
    const segs: {pos: string, start: number, end: number}[] = []
    let m: RegExpExecArray | null
    while ((m = POS_RE.exec(cn)) !== null) {
      segs.push({pos: m[1], start: POS_RE.lastIndex, end: cn.length})
      if (segs.length > 1) segs[segs.length - 2].end = m.index
    }
    if (segs.length === 0) return [{pos: '', cn: cn.trim(), en: (en || '').trim()}]
    const cnParts = segs.map(s => ({pos: s.pos, text: cn.slice(s.start, s.end).trim()}))
    const enParts: {pos: string, text: string}[] = []
    if (en) {
      const enRe = /(v\.t\.|v\.i\.|vt\.|vi\.|v\.|n\.|adj\.|adv\.|prep\.|conj\.|int\.|pron\.|abbr\.)\s*/g
      const enSegs: {pos: string, start: number, end: number}[] = []
      let em: RegExpExecArray | null
      while ((em = enRe.exec(en)) !== null) {
        enSegs.push({pos: em[1], start: enRe.lastIndex, end: en.length})
        if (enSegs.length > 1) enSegs[enSegs.length - 2].end = em.index
      }
      enParts.push(...enSegs.map(s => ({pos: s.pos, text: en.slice(s.start, s.end).trim()})))
    }
    return cnParts.map((c, i) => ({pos: c.pos, cn: c.text, en: enParts[i]?.text || ''}))
  }

  /** 解析"|"分隔的例句为数组 */
  private _parseExamples(raw?: string | null): string[] {
    if (!raw) return []
    return raw.split(/\s*\|\s*/).filter(Boolean)
  }

  private _hasChinese(text: string) {
    return /[\u4e00-\u9fff]/.test(text)
  }

  private _parseExamplePairs(raw?: string | null): Array<{ en: string; zh: string | null }> {
    return this._parseExamples(raw)
      .map((entry) => {
        const lines = entry
          .split(/\r?\n/)
          .map((line) => line.trim())
          .filter(Boolean)
        if (lines.length >= 2) {
          const english = lines.find((line) => !this._hasChinese(line)) ?? lines[0]
          const chinese = lines.find((line) => this._hasChinese(line)) ?? null
          return { en: english, zh: chinese }
        }
        const compact = lines[0] ?? ''
        const splitIndex = compact.search(/[\u4e00-\u9fff]/)
        if (splitIndex > 0) {
          return {
            en: compact.slice(0, splitIndex).trim(),
            zh: compact.slice(splitIndex).trim() || null
          }
        }
        return { en: compact, zh: null }
      })
      .filter((item) => item.en || item.zh)
  }

  /** 安全解析 JSON 字段（后端 examXxxData 格式 {"items":[...]}） */
  private _parseCollocationEntries(raw?: string | null): Array<{ phrase: string; zh: string | null }> {
    if (!raw) return []
    return raw
      .split(/[;\n]/)
      .map((line) => line.trim())
      .filter(Boolean)
      .map((line) => {
        const splitIndex = line.search(/[\u4e00-\u9fff]/)
        if (splitIndex > 0) {
          return {
            phrase: line.slice(0, splitIndex).trim(),
            zh: line.slice(splitIndex).trim() || null
          }
        }
        return { phrase: line, zh: null }
      })
      .filter((item) => item.phrase)
  }

  private _parseJSON<T>(json?: string | null): T[] {
    if (!json) return []
    try { return ((JSON.parse(json) as {items?: T[]}).items) ?? [] } catch { return [] }
  }

  private _mergedCollocations(): Array<{ phrase: string; zh: string | null; freq: number | null }> {
    const rawItems = this._parseCollocationEntries(this.detail?.collocations)
    const examItems = this._parseJSON<{ phrase: string; freq: number }>(this.detail?.examCollocationData)
    const merged = new Map<string, { phrase: string; zh: string | null; freq: number | null }>()

    for (const item of rawItems) {
      merged.set(item.phrase.toLowerCase(), { phrase: item.phrase, zh: item.zh, freq: null })
    }

    for (const item of examItems) {
      const key = item.phrase.toLowerCase()
      const current = merged.get(key)
      merged.set(key, {
        phrase: current?.phrase ?? item.phrase,
        zh: current?.zh ?? null,
        freq: item.freq
      })
    }

    return [...merged.values()]
  }

  private _defaultTab(detail?: WordDetailResp | null): string {
    if (!detail) return 'collocation'
    if (detail.collocations || this._parseJSON(detail.examCollocationData).length) return 'collocation'
    if (detail.inflections || this._parseJSON(detail.examInflectionData).length) return 'inflection'
    if (detail.morpheme || detail.etymologyStory) return 'morpheme'
    if (detail.derivSynAnt) return 'deriv'
    return 'collocation'
  }

  /** inflection form 枚举转中文 */
  private _inflForm(form: string): string {
    const MAP: Record<string, string> = {
      past: '过去式', past_participle: '过去分词',
      present_participle: '现在分词', third_singular: '三单',
      plural: '复数', singular: '单数',
      comparative: '比较级', superlative: '最高级',
    }
    return MAP[form] ?? form
  }

  private goBack() {
    const mode = appStore.getState().study.mode
    actions.setRouteTransition(mode === 'NEW' ? 'learn' : 'review')
    navigate('/')
  }

  render() {
    // doneCount：本组内已「毕业」的单词数；totalCount：本组总词数（如 20）
    const done = this.group?.doneCount ?? 0
    const total = this.group?.totalCount ?? 0
    // 顶栏「当前第几张 / 总数」：done + 1（把当前这张算进去）
    const badgeNum = done + (this.nextItem ? 1 : 0)
    const progressPct = total > 0 ? Math.round((done / total) * 100) : 0

    const noActiveGroup = this.group == null && !this._restoring
    // 仅当批次状态为 FINISHED 或 已毕业数 >= 总数 时视为完成；nextItem 为 null 可能是「暂无到期词」而非整组结束
    const finished = this.group != null && (this.group.status === 'FINISHED' || (total > 0 && done >= total))
    const noNext = this.group != null && this.group.nextItem == null && !finished

    const showRating = !noActiveGroup && !finished && !noNext
    const examplePairs = this._parseExamplePairs(this.detail?.examExamples || this.detail?.extraExamples)
    const contextItems = this._parseJSON<{year:number,source:string,context:string,key:string}>(this.detail?.examContextData)
    const collocationItems = this._mergedCollocations()
    const inflectionItems = this._parseJSON<{form:string,word:string}>(this.detail?.examInflectionData)
    const exampleSummaryCount = examplePairs.length + contextItems.length

    return html`
      <section class="study-page study-page--card ${this.enterClass} ${this._isMobileCardLayout ? 'study-page--card-compact' : ''}">

        <!-- 顶部 Study Header -->
        <header class="study-header">
          <button class="back-btn" @click=${this.goBack} aria-label="返回">
            ${iconArrowLeft}<span class="back-btn-label">返回</span>
          </button>

          <div class="study-progress-wrap" aria-label="学习进度 ${badgeNum}/${total}">
            <div class="study-progress-bar">
              <div class="study-progress-fill" style="width:${progressPct}%"></div>
            </div>
            <span class="study-progress-count">${badgeNum}/${total}</span>
          </div>

          <button class="btn ghost study-switch-btn" @click=${() => navigate('/study/a4')} aria-label="切换到 A4">
            <span class="study-switch-label study-switch-label--full">切换 A4</span>
            <span class="study-switch-label study-switch-label--compact">A4</span>
          </button>
        </header>

        <!-- 主体滚动区 -->
        <div class="study-body">

          ${this.group == null && this._restoring
            ? html`
                <div class="card-study study-card-main">
                  <div class="card-head">
                    <div class="skeleton" style="height:clamp(36px,6vw,52px);width:52%;margin-bottom:10px;"></div>
                    <div class="skeleton" style="height:22px;width:40%;"></div>
                  </div>
                  <div class="meaning-section">
                    <div class="skeleton" style="height:22px;width:75%;margin-bottom:8px;"></div>
                    <div class="skeleton" style="height:16px;width:60%;margin-bottom:16px;"></div>
                    <div class="skeleton" style="height:22px;width:60%;margin-bottom:8px;"></div>
                    <div class="skeleton" style="height:16px;width:50%;"></div>
                  </div>
                </div>
              `
          : noActiveGroup
            ? html`
                <div class="card-study center">
                  <h2>暂无进行中的学习</h2>
                  <p class="muted">当前没有未完成的学习批次，请从首页开始学新词或复习。</p>
                  <button class="btn primary" @click=${() => navigate('/')}>返回首页</button>
                </div>
              `
            : finished || noNext
            ? html`
                <div class="card-study center">
                  <h2>${finished ? '本组已完成 🎉' : '暂无下一题'}</h2>
                  <p class="muted">
                    ${finished
                      ? `已完成 ${done}/${total} 个单词`
                      : (noNext && this.group?.nextDueAt)
                        ? `本组还有 ${total - done} 个未完成，下次可学习：${this.group.nextDueAt}`
                        : '当前没有到期的单词，请稍后再试或返回首页。'}
                  </p>
                  <button class="btn primary" @click=${() => navigate('/')}>返回首页</button>
                </div>
              `
            : html`
                ${/* ── 卡片一：单词 + 音标 + 逐词性释义 ── */null}
                <div class="card-study study-card-main">
                  <div class="card-head">
                    <button class="card-word-title card-word-button" type="button" @click=${() => this.playCurrentWord()}>
                      ${this.nextItem?.word || '—'}
                    </button>
                    <div class="phonetics">
                      ${(this.detail?.phoneticUs || this.nextItem?.phoneticUs)
                        ? html`<button class="phonetics-tag--us" @click=${() => this.playCurrentWord('US')} title="播放美音">美 /${this.detail?.phoneticUs || this.nextItem?.phoneticUs}/</button>`
                        : null}
                      ${(this.detail?.phoneticUk || this.nextItem?.phoneticUk)
                        ? html`<button class="phonetics-tag--uk" @click=${() => this.playCurrentWord('UK')} title="播放英音">英 /${this.detail?.phoneticUk || this.nextItem?.phoneticUk}/</button>`
                        : null}
                    </div>
                  </div>

                  <div class="meaning-section">
                    ${this.detail == null
                      ? html`
                          <div class="skeleton" style="height:22px;width:80%;margin-bottom:8px;"></div>
                          <div class="skeleton" style="height:16px;width:65%;margin-bottom:16px;"></div>
                          <div class="skeleton" style="height:22px;width:62%;margin-bottom:8px;"></div>
                          <div class="skeleton" style="height:16px;width:55%;"></div>
                        `
                      : this._parseMeanings(
                          this.detail.examMeaning || this.nextItem?.coreMeaning,
                          this.detail.fullMeaning
                        ).map(m => html`
                          <div class="meaning-row">
                            ${m.pos ? html`<span class="pos-tag">${m.pos}</span>` : null}
                            <div class="meaning-body">
                              <p class="meaning-cn">${m.cn}</p>
                              ${m.en ? html`<p class="meaning-en">${m.en}</p>` : null}
                            </div>
                          </div>
                        `)}
                  </div>
                </div>

                ${/* ── 卡片二：例句 + 考题语境 ── */null}
                ${this.detail != null && (examplePairs.length > 0 || contextItems.length > 0)
                  ? html`
                      <div
                        class="card-example study-card-example ${this._isMobileCardLayout && exampleSummaryCount > 1 && !this._examplesExpanded ? 'is-collapsed' : ''}"
                        @click=${() => {
                          if (this._isMobileCardLayout && exampleSummaryCount > 1 && !this._examplesExpanded) {
                            this._examplesExpanded = true
                          }
                        }}
                      >
                        <p class="section-label">例句与语境</p>
                        ${this._isMobileCardLayout
                          ? examplePairs.slice(0, this._examplesExpanded ? examplePairs.length : 1).map((example) => html`
                              <div class="example-pair">
                                <p class="example-line">${example.en}</p>
                                ${example.zh ? html`<p class="example-line example-line--translation">${example.zh}</p>` : null}
                              </div>
                            `)
                          : examplePairs.map((example) => html`
                              <div class="example-pair">
                                <p class="example-line">${example.en}</p>
                                ${example.zh ? html`<p class="example-line example-line--translation">${example.zh}</p>` : null}
                              </div>
                            `)}
                        ${(this._isMobileCardLayout && examplePairs.length > 0 && !this._examplesExpanded
                          ? []
                          : contextItems.slice(0, this._isMobileCardLayout && !this._examplesExpanded ? 1 : contextItems.length)
                        ).map((ctx, ci) => {
                          const revealed = this._revealedCtx.has(ci)
                          return html`
                          <div class="exam-ctx">
                            ${this._isMobileCardLayout ? null : html`<span class="exam-ctx-badge">${ctx.year} · ${ctx.source}</span>`}
                            <p class="example-line">${ctx.context.replace(/___+/, '______')}</p>
                            ${revealed
                              ? html`<p class="exam-ctx-ans">${ctx.key}</p>`
                              : html`<button class="exam-ctx-reveal" @click=${(event: Event) => {
                                  event.stopPropagation()
                                  this._revealedCtx = new Set([...this._revealedCtx, ci])
                                }}>\u70b9\u51fb\u67e5\u770b\u7b54\u6848</button>`}
                          </div>`
                        })}
                      </div>
                    `
                  : null}

                ${/* ── 卡片三：词组 / 词根 / 同反义 Tab 卡 ── */null}
                ${this.detail != null
                  ? html`
                      <div class="card-secondary study-card-secondary">
                        <div class="card-tabs" role="tablist">
                          ${(this.detail.collocations || this.detail.examCollocationData)
                            ? html`<button role="tab" class="card-tab ${this._tab === 'collocation' ? 'is-active' : ''}"
                                @click=${() => { this._tab = 'collocation' }}>词组搭配</button>`
                            : null}
                          ${(this.detail?.inflections || inflectionItems.length)
                            ? html`<button role="tab" class="card-tab ${this._tab === 'inflection' ? 'is-active' : ''}"
                                @click=${() => { this._tab = 'inflection' }}>变形</button>`
                            : null}
                          ${(this.detail.morpheme || this.detail.etymologyStory)
                            ? html`<button role="tab" class="card-tab ${this._tab === 'morpheme' ? 'is-active' : ''}"
                                @click=${() => { this._tab = 'morpheme' }}>词根词缀</button>`
                            : null}
                          ${this.detail.derivSynAnt
                            ? html`<button role="tab" class="card-tab ${this._tab === 'deriv' ? 'is-active' : ''}"
                                @click=${() => { this._tab = 'deriv' }}>同反义 / 派生</button>`
                            : null}
                        </div>

                        <div class="card-panel">
                          ${this._tab === 'collocation' ? html`
                            ${collocationItems.length
                              ? html`
                                  <p class="section-label">词组搭配</p>
                                  ${collocationItems.map((item) => html`
                                    <div class="colloc-row">
                                      <div class="colloc-copy">
                                        <p class="colloc-phrase">${item.phrase}</p>
                                        ${item.zh ? html`<p class="colloc-translation">${item.zh}</p>` : null}
                                      </div>
                                      ${item.freq != null ? html`<span class="colloc-freq">×${item.freq}</span>` : null}
                                    </div>
                                  `)}
                                `
                              : null}
                          ` : this._tab === 'inflection' ? html`
                            ${(this.detail?.inflections || this._parseJSON(this.detail?.examInflectionData).length)
                              ? html`
                                  <p class="section-label section-label--top">变形</p>
                                  ${this.detail?.inflections
                                    ? html`<p class="inflect-raw">${this.detail?.inflections}</p>`
                                    : null}
                                  ${inflectionItems.map(inf => html`
                                    <div class="inflect-row">
                                      <span class="inflect-form">${this._inflForm(inf.form)}</span>
                                      <span class="inflect-word">${inf.word}</span>
                                    </div>
                                  `)}
                                `
                              : null}
                          ` : this._tab === 'morpheme' ? html`
                            ${this.detail.morpheme
                              ? html`
                                  <p class="section-label">词根词缀</p>
                                  <p class="morph-text">${this.detail.morpheme}</p>
                                `
                              : null}
                            ${this.detail.etymologyStory
                              ? html`
                                  <p class="section-label section-label--top">词源故事</p>
                                  <p class="morph-text">${this.detail.etymologyStory}</p>
                                `
                              : null}
                          ` : this._tab === 'deriv' ? html`
                            ${this.detail.derivSynAnt
                              ? html`
                                  <p class="section-label">同义词 / 反义词 / 派生</p>
                                  <p class="morph-text">${this.detail.derivSynAnt}</p>
                                `
                              : null}
                          ` : null}
                        </div>
                      </div>
                    `
                  : null}

                ${this.lastGrade?.dueAt
                  ? html`<p class="hint interval-hint study-body-hint">上次预计下次：${this.lastGrade.dueAt}</p>`
                  : null}
              `}

        </div>

        <!-- 底部评分栏（sticky，仅在有题目时显示） -->
        ${showRating
          ? html`
              <div class="rating-bar" role="group" aria-label="评分">
                <button class="rate-btn rate-btn-1" ?disabled=${this.pending} @click=${() => this.grade(1)}>
                  <span class="rate-btn-name">重来</span>
                </button>
                <button class="rate-btn rate-btn-2" ?disabled=${this.pending} @click=${() => this.grade(2)}>
                  <span class="rate-btn-name">困难</span>
                </button>
                <button class="rate-btn rate-btn-3" ?disabled=${this.pending} @click=${() => this.grade(3)}>
                  <span class="rate-btn-name">良好</span>
                </button>
                <button class="rate-btn rate-btn-4" ?disabled=${this.pending} @click=${() => this.grade(4)}>
                  <span class="rate-btn-name">简单</span>
                </button>
              </div>
              <p class="hint rating-hint">键盘 1–4 快捷评分</p>
            `
          : null}

      </section>
    `
  }
}
