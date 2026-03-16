import { LitElement, html } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import '../components/app-header'
import '../components/app-heatmap'
import { appStore } from '../state/store'
import { api } from '../services/api'
import { wsClient } from '../services/ws-client'
import { navigate } from '../router'
import { refreshDashboardStatsRest } from '../state/dashboard-sync'
import type { HeatmapPointResp } from '../types'

@customElement('page-dashboard')
export class PageDashboard extends LitElement {
  @state() private summary = appStore.getState().study.summary
  @state() private today = appStore.getState().study.today
  @state() private wordbooks = appStore.getState().wordbook.list
  @state() private heatmap: HeatmapPointResp[] = appStore.getState().study.heatmap
  @state() private streakSource: HeatmapPointResp[] = appStore.getState().study.heatmap
  @state() private heatmapMode: 'week' | 'month' | 'year' = 'year'
  @state() private heatmapYears: number[] = []
  @state() private selectedYear = new Date().getFullYear()
  @state() private selectedMonth = new Date().getMonth() + 1
  @state() private selectedWeek = Math.floor((this.getDayOfYear(new Date()) - 1) / 7) + 1
  @state() private heatmapRangeStart = ''
  @state() private heatmapRangeEnd = ''
  @state() private pickerMode: 'week' | 'month' | 'year' | null = null
  @state() private pickerYear = this.selectedYear
  @state() private pickerMonth = this.selectedMonth
  @state() private pickerWeek = this.selectedWeek
  private unsubscribe?: () => void
  private readonly yearHeatmapCache = new Map<number, HeatmapPointResp[]>()
  private syncInFlight = false
  private readonly handleWindowFocus = () => {
    void this.syncDashboardSnapshot()
  }
  private readonly handleVisibilityChange = () => {
    if (document.visibilityState === 'visible') {
      void this.syncDashboardSnapshot()
    }
  }

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.summary = state.study.summary
      this.today = state.study.today
      this.wordbooks = state.wordbook.list
      if (!this.streakSource.length && state.study.heatmap.length) {
        this.streakSource = state.study.heatmap
      }
    })
    window.addEventListener('focus', this.handleWindowFocus)
    document.addEventListener('visibilitychange', this.handleVisibilityChange)
    void (async () => {
      await this.syncDashboardSnapshot()
      await this.refreshHeatmapYears()
      await this.refreshStreakHeatmap()
      await this.refreshHeatmap()
    })()
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    window.removeEventListener('focus', this.handleWindowFocus)
    document.removeEventListener('visibilitychange', this.handleVisibilityChange)
    super.disconnectedCallback()
  }

  private async syncDashboardSnapshot() {
    const state = appStore.getState()
    if (!state.auth.token || this.syncInFlight) return
    this.syncInFlight = true
    try {
      await refreshDashboardStatsRest()
      if (state.ws.connected) {
        void wsClient.sendDashboardSync(365).catch(() => {})
      }
    } catch {
      await refreshDashboardStatsRest().catch(() => {})
    } finally {
      this.syncInFlight = false
    }
  }

  private getDayOfYear(date: Date) {
    const start = new Date(date.getFullYear(), 0, 0)
    const diff = date.getTime() - start.getTime()
    return Math.floor(diff / 86400000)
  }

  private toDateKey(date: Date) {
    return date.toISOString().slice(0, 10)
  }

  private setHeatmapRange(start: Date, end: Date) {
    this.heatmapRangeStart = this.toDateKey(start)
    this.heatmapRangeEnd = this.toDateKey(end)
  }

  private getWeekOptions(year: number) {
    const options: Array<{ value: number; label: string; start: Date; end: Date }> = []
    const firstDay = new Date(year, 0, 1)
    const lastDay = new Date(year, 11, 31)
    let cursor = new Date(firstDay)
    let index = 1
    while (cursor <= lastDay) {
      const start = new Date(cursor)
      const end = new Date(cursor)
      end.setDate(start.getDate() + 6)
      if (end > lastDay) end.setTime(lastDay.getTime())
      const label = `第 ${index} 周 · ${start.getMonth() + 1}/${start.getDate()} - ${end.getMonth() + 1}/${end.getDate()}`
      options.push({ value: index, label, start, end })
      cursor = new Date(end)
      cursor.setDate(end.getDate() + 1)
      index += 1
    }
    return options
  }

  private async getYearHeatmap(year: number) {
    const cached = this.yearHeatmapCache.get(year)
    if (cached) return cached
    const points = await api.stats.heatmap(undefined, year)
    this.yearHeatmapCache.set(year, points)
    return points
  }

  private sliceHeatmap(points: HeatmapPointResp[], start: Date, end: Date) {
    const startKey = this.toDateKey(start)
    const endKey = this.toDateKey(end)
    return points.filter((point) => point.statDate >= startKey && point.statDate <= endKey)
  }

  private async refreshHeatmap() {
    try {
      const yearPoints = await this.getYearHeatmap(this.selectedYear)
      if (this.heatmapMode === 'week') {
        const option = this.getWeekOptions(this.selectedYear).find((item) => item.value === this.selectedWeek) ?? this.getWeekOptions(this.selectedYear)[0]
        this.heatmap = option ? this.sliceHeatmap(yearPoints, option.start, option.end) : []
        if (option) this.setHeatmapRange(option.start, option.end)
        return
      }
      if (this.heatmapMode === 'month') {
        const start = new Date(this.selectedYear, this.selectedMonth - 1, 1)
        const end = new Date(this.selectedYear, this.selectedMonth, 0)
        this.heatmap = this.sliceHeatmap(yearPoints, start, end)
        this.setHeatmapRange(start, end)
        return
      }
      const start = new Date(this.selectedYear, 0, 1)
      const end = new Date(this.selectedYear, 11, 31)
      this.heatmap = yearPoints
      this.setHeatmapRange(start, end)
    } catch {
      // Use cached data from store when the request fails.
    }
  }

  private async refreshHeatmapYears() {
    try {
      const years = await api.stats.years()
      this.heatmapYears = years
      if (!years.includes(this.selectedYear) && years.length > 0) {
        this.selectedYear = years[0]
        this.pickerYear = years[0]
      }
    } catch {
      this.heatmapYears = [this.selectedYear]
    }
  }

  private async refreshStreakHeatmap() {
    try {
      this.streakSource = await api.stats.heatmap(365)
    } catch {
      // Keep cached streak source from store.
    }
  }

  private formatNextDue(value: string | null | undefined) {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return ''
    return new Intl.DateTimeFormat('zh-CN', {
      month: 'numeric',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    }).format(date)
  }

  private computeStreak() {
    const source = this.streakSource.length ? this.streakSource : this.heatmap
    const map = new Map(source.map((point) => [point.statDate, point.totalDone]))
    let streak = 0
    const today = new Date()
    for (let i = 0; i < 365; i += 1) {
      const date = new Date(today)
      date.setDate(today.getDate() - i)
      const key = date.toISOString().slice(0, 10)
      if ((map.get(key) ?? 0) > 0) streak += 1
      else break
    }
    return streak
  }

  private getProgress() {
    const wordbook = this.wordbooks.find((item) => item.current)
    const total = wordbook?.totalWords ?? 0
    const managed = wordbook?.reviewStageWords ?? 0
    return {
      managed,
      total,
      pct: total > 0 ? Math.round((managed / total) * 100) : 0,
    }
  }

  private getHeatmapStats() {
    const activeDays = this.heatmap.filter((point) => point.totalDone > 0)
    const bestDay = activeDays.reduce<HeatmapPointResp | null>((best, point) => {
      if (!best || point.totalDone > best.totalDone) return point
      return best
    }, null)
    const recentTotal = this.heatmap.slice(-7).reduce((sum, point) => sum + point.totalDone, 0)
    return { activeDays: activeDays.length, bestDay, recentTotal }
  }

  private getHeatmapTitle() {
    if (this.heatmapMode === 'week') {
      return `${this.selectedYear} 年第 ${this.selectedWeek} 周热力图`
    }
    if (this.heatmapMode === 'month') {
      return `${this.selectedYear} 年 ${this.selectedMonth} 月热力图`
    }
    return `${this.selectedYear} 年学习热力图`
  }

  private openPicker(mode: 'week' | 'month' | 'year') {
    this.pickerMode = mode
    this.pickerYear = this.selectedYear
    this.pickerMonth = this.selectedMonth
    this.pickerWeek = this.selectedWeek
  }

  private closePicker() {
    this.pickerMode = null
  }

  private async applyPicker() {
    if (!this.pickerMode) return
    this.heatmapMode = this.pickerMode
    this.selectedYear = this.pickerYear
    if (this.pickerMode === 'month') {
      this.selectedMonth = this.pickerMonth
    }
    if (this.pickerMode === 'week') {
      this.selectedWeek = this.pickerWeek
    }
    await this.refreshHeatmap()
    this.closePicker()
  }

  render() {
    const wordbook = this.wordbooks.find((item) => item.current)
    const progress = this.getProgress()
    const streak = this.computeStreak()
    const heatmapStats = this.getHeatmapStats()
    const newDone = this.today?.newDone ?? 0
    const reviewDone = this.today?.reviewDone ?? 0
    const againCount = this.today?.againCount ?? 0
    const hardCount = this.today?.hardCount ?? 0
    const goodCount = this.today?.goodCount ?? 0
    const easyCount = this.today?.easyCount ?? 0
    const totalDone = newDone + reviewDone
    const dueCount = this.summary?.dueCount ?? 0
    const nextDue = this.summary?.nextDueAt ? this.formatNextDue(this.summary?.nextDueAt) : ''
    const heatmapTitle = this.getHeatmapTitle()
    const chips = [
      progress.pct > 0 ? html`<span class="dashboard-chip"><strong>${progress.pct}%</strong> 复习进度</span>` : null,
      dueCount > 0 ? html`<span class="dashboard-chip"><strong>${dueCount}</strong> 待复习</span>` : null,
      nextDue ? html`<span class="dashboard-chip"><strong>${nextDue}</strong> 下次到期</span>` : null,
    ].filter(Boolean)

    const gradHue = ((wordbook?.id ?? 1) * 37) % 360
    const gradBg = `linear-gradient(135deg, hsl(${gradHue},60%,60%), hsl(${(gradHue + 36) % 360},68%,52%))`

    return html`
      <div class="dashboard-page">
        <app-header title="仪表盘" back-href="/"></app-header>

        <section class="dashboard-hero">
          <div class="dashboard-hero-copy">
            <h1 class="dashboard-hero-title">学习总览</h1>
            <p class="dashboard-hero-sub">
              ${wordbook ? '围绕当前词书查看复习进度、到期计划和学习热力图。' : '先在设置里选择一个词书，再回到这里查看学习进度。'}
            </p>

            ${chips.length ? html`<div class="dashboard-chip-row">${chips}</div>` : null}

            <div class="dashboard-actions">
              <button class="dashboard-action-btn dashboard-action-btn--primary" @click=${() => navigate('/settings?from=dashboard')}>
                切换词书
              </button>
              <button class="dashboard-action-btn" @click=${() => navigate('/my-content?from=dashboard')}>
                查看内容
              </button>
            </div>
          </div>

          <div class="dashboard-hero-panel">
            <div class="dashboard-book-card">
              <div class="dashboard-book-art" style="background:${gradBg}">
                <span>${wordbook?.name?.slice(0, 1) ?? '词'}</span>
              </div>
              <div class="dashboard-book-info">
                <div class="dashboard-book-title-wrap">
                  <div class="dashboard-book-title">${wordbook?.name ?? '未选择词书'}</div>
                </div>
                <div class="dashboard-progress-wrap">
                  <div class="dashboard-progress-track">
                    <div class="dashboard-progress-fill" style="width:${progress.pct}%"></div>
                  </div>
                  <div class="dashboard-progress-label">
                    <span>${wordbook ? `${progress.managed} / ${progress.total} 已进入复习阶段` : '请选择词书开始建立学习计划'}</span>
                    <strong>${progress.pct}%</strong>
                  </div>
                </div>
              </div>
            </div>

            <div class="dashboard-quick-grid">
              <div class="dashboard-quick-card">
                <span class="dashboard-quick-label">待复习词数</span>
                <strong class="dashboard-quick-value">${dueCount}</strong>
                <span class="dashboard-quick-foot">当前词书</span>
              </div>
              <div class="dashboard-quick-card">
                <span class="dashboard-quick-label">最近 7 天</span>
                <strong class="dashboard-quick-value">${heatmapStats.recentTotal}</strong>
                <span class="dashboard-quick-foot">次完成</span>
              </div>
            </div>
          </div>
        </section>

        <section class="dashboard-grid">
          <article class="dashboard-panel dashboard-panel--today">
            <div class="dashboard-panel-head">
              <div>
                <h2 class="dashboard-panel-title">今日学习</h2>
              </div>
              <div class="dashboard-total-pill">${totalDone} 次完成</div>
            </div>

            <div class="dashboard-today-grid">
              <div class="dashboard-today-card">
                <span class="dashboard-today-label">今日新背</span>
                <span class="dashboard-today-num dashboard-today-num--new">${newDone}</span>
              </div>
              <div class="dashboard-today-card">
                <span class="dashboard-today-label">今日复习</span>
                <span class="dashboard-today-num dashboard-today-num--review">${reviewDone}</span>
              </div>
            </div>

            <div class="dashboard-grade-grid">
              <div class="dashboard-grade-card">
                <span class="dashboard-grade-label">重来</span>
                <strong class="dashboard-grade-value">${againCount}</strong>
              </div>
              <div class="dashboard-grade-card">
                <span class="dashboard-grade-label">困难</span>
                <strong class="dashboard-grade-value">${hardCount}</strong>
              </div>
              <div class="dashboard-grade-card">
                <span class="dashboard-grade-label">良好</span>
                <strong class="dashboard-grade-value">${goodCount}</strong>
              </div>
              <div class="dashboard-grade-card">
                <span class="dashboard-grade-label">简单</span>
                <strong class="dashboard-grade-value">${easyCount}</strong>
              </div>
            </div>
          </article>

          <article class="dashboard-panel dashboard-panel--stats">
            <div class="dashboard-panel-head">
              <div><h2 class="dashboard-panel-title">学习节奏</h2></div>
            </div>

            <div class="dashboard-rhythm-list">
              <div class="dashboard-rhythm-item">
                <span>活跃天数</span>
                <strong>${heatmapStats.activeDays}</strong>
              </div>
              <div class="dashboard-rhythm-item">
                <span>最佳单日</span>
                <strong>${heatmapStats.bestDay?.totalDone ?? 0}</strong>
              </div>
              <div class="dashboard-rhythm-item">
                <span>当前批次</span>
                <strong>${this.summary?.hasActiveGroup ? '进行中' : '空闲'}</strong>
              </div>
            </div>
          </article>
        </section>

        <section class="dashboard-panel dashboard-panel--heatmap">
          <div class="dashboard-panel-head">
            <div>
              <h2 class="dashboard-panel-title">${heatmapTitle}</h2>
            </div>
            <div class="dashboard-streak-badge">
              活跃天数 <strong>${streak}</strong> 天
            </div>
          </div>

          <div class="dashboard-heatmap-toolbar">
            <div class="dashboard-heatmap-modes">
              ${(['week', 'month', 'year'] as const).map((mode) => html`
                <button
                  class="dashboard-heatmap-mode ${this.heatmapMode === mode ? 'active' : ''}"
                  @click=${async () => {
                    if (this.heatmapMode === mode) return
                    this.heatmapMode = mode
                    if (mode === 'year') {
                      this.selectedYear = this.pickerYear
                    }
                    await this.refreshHeatmap()
                  }}
                  @dblclick=${() => this.openPicker(mode)}
                >
                  ${mode === 'week' ? '周' : mode === 'month' ? '月' : '年'}
                </button>
              `)}
            </div>
          </div>

          <app-heatmap
            .points=${this.heatmap}
            .mode=${this.heatmapMode}
            .days=${this.heatmapMode === 'week' ? 7 : this.heatmapMode === 'month' ? 31 : 365}
            .rangeStart=${this.heatmapRangeStart}
            .rangeEnd=${this.heatmapRangeEnd}
          ></app-heatmap>
        </section>

        ${this.pickerMode
          ? html`
              <div class="dashboard-picker-backdrop" @click=${() => this.closePicker()}>
                <div class="dashboard-picker" @click=${(event: Event) => event.stopPropagation()}>
                  <h3 class="dashboard-picker-title">
                    选择${this.pickerMode === 'week' ? '周' : this.pickerMode === 'month' ? '月' : '年'}热力图
                  </h3>

                  <label class="dashboard-picker-field">
                    <span>年份</span>
                    <select .value=${String(this.pickerYear)} @change=${(event: Event) => {
                      this.pickerYear = Number((event.target as HTMLSelectElement).value)
                      if (this.pickerMode === 'week') this.pickerWeek = 1
                      if (this.pickerMode === 'month') this.pickerMonth = 1
                    }}>
                      ${this.heatmapYears.map((year) => html`<option value=${year}>${year} 年</option>`)}
                    </select>
                  </label>

                  ${this.pickerMode === 'month'
                    ? html`
                        <label class="dashboard-picker-field">
                          <span>月份</span>
                          <select .value=${String(this.pickerMonth)} @change=${(event: Event) => {
                            this.pickerMonth = Number((event.target as HTMLSelectElement).value)
                          }}>
                            ${Array.from({ length: 12 }, (_, index) => index + 1).map((month) => html`<option value=${month}>${month} 月</option>`)}
                          </select>
                        </label>
                      `
                    : null}

                  ${this.pickerMode === 'week'
                    ? html`
                        <label class="dashboard-picker-field">
                          <span>周次</span>
                          <select .value=${String(this.pickerWeek)} @change=${(event: Event) => {
                            this.pickerWeek = Number((event.target as HTMLSelectElement).value)
                          }}>
                            ${this.getWeekOptions(this.pickerYear).map((week) => html`<option value=${week.value}>${week.label}</option>`)}
                          </select>
                        </label>
                      `
                    : null}

                  <div class="dashboard-picker-actions">
                    <button class="dashboard-action-btn" @click=${() => this.closePicker()}>取消</button>
                    <button class="dashboard-action-btn dashboard-action-btn--primary" @click=${async () => this.applyPicker()}>确定</button>
                  </div>
                </div>
              </div>
            `
          : null}
      </div>
    `
  }
}
