import { LitElement, html } from 'lit'
import { customElement, property } from 'lit/decorators.js'
import type { HeatmapPointResp } from '../types'

@customElement('app-heatmap')
export class AppHeatmap extends LitElement {
  @property({ attribute: false }) points: HeatmapPointResp[] = []
  @property({ type: Number }) days = 365
  @property({ type: String }) mode: 'week' | 'month' | 'year' = 'year'
  @property({ type: String, attribute: 'range-start' }) rangeStart = ''
  @property({ type: String, attribute: 'range-end' }) rangeEnd = ''

  createRenderRoot() {
    return this
  }

  private buildMap() {
    const points = [...this.points].sort((a, b) => a.statDate.localeCompare(b.statDate))
    const map = new Map<string, HeatmapPointResp>()
    for (const point of points) {
      map.set(point.statDate, point)
    }
    return map
  }

  private buildDays() {
    if (this.rangeStart && this.rangeEnd) {
      const first = new Date(this.rangeStart)
      const last = new Date(this.rangeEnd)
      const list: string[] = []
      for (let date = new Date(first); date <= last; date.setDate(date.getDate() + 1)) {
        list.push(date.toISOString().slice(0, 10))
      }
      return list
    }

    const points = [...this.points].sort((a, b) => a.statDate.localeCompare(b.statDate))
    if (points.length > 0) {
      const first = new Date(points[0].statDate)
      const last = new Date(points[points.length - 1].statDate)
      const list: string[] = []
      for (let date = new Date(first); date <= last; date.setDate(date.getDate() + 1)) {
        list.push(date.toISOString().slice(0, 10))
      }
      return list
    }

    const today = new Date()
    const list: string[] = []
    for (let i = this.days - 1; i >= 0; i -= 1) {
      const date = new Date(today)
      date.setDate(today.getDate() - i)
      list.push(date.toISOString().slice(0, 10))
    }
    return list
  }

  private formatTooltip(date: string, total: number) {
    const target = new Date(date)
    if (Number.isNaN(target.getTime())) return `${date} · ${total} 次`
    return `${target.getMonth() + 1}月${target.getDate()}日 · ${total} 次`
  }

  render() {
    const map = this.buildMap()
    const days = this.buildDays()
    const max = Math.max(1, ...this.points.map((point) => point.totalDone))
    const leadingEmpty = this.mode === 'week' ? 0 : days.length ? new Date(days[0]).getDay() : 0
    const cells: Array<string | null> = Array.from({ length: leadingEmpty }, () => null)
    cells.push(...days)
    if (this.mode !== 'week') {
      const trailingEmpty = (7 - (cells.length % 7 || 7)) % 7
      cells.push(...Array.from({ length: trailingEmpty }, () => null))
    }
    const gridClass =
      this.mode === 'week'
        ? 'heatmap-grid heatmap-grid--week'
        : this.mode === 'month'
          ? 'heatmap-grid heatmap-grid--month'
          : 'heatmap-grid heatmap-grid--year'
    return html`
      <div class="heatmap-shell heatmap-shell--${this.mode}">
        <div class="heatmap-scroll">
          <div class=${gridClass} role="grid" aria-label="学习热力图">
            ${cells.map((date) => {
              if (!date) {
                return html`<div class="heatmap-cell heatmap-cell--empty" aria-hidden="true"></div>`
              }
              const point = map.get(date)
              const total = point?.totalDone ?? 0
              const level = Math.min(4, Math.round((total / max) * 4))
              return html`
                <div
                  class="heatmap-cell level-${level}"
                  title="${this.formatTooltip(date, total)}"
                  role="gridcell"
                  aria-label="${this.formatTooltip(date, total)}"
                ></div>
              `
            })}
          </div>
        </div>

        <div class="heatmap-legend" aria-hidden="true">
          ${[0, 1, 2, 3, 4].map((level) => html`<span class="heatmap-legend-cell level-${level}"></span>`)}
        </div>
      </div>
    `
  }
}
