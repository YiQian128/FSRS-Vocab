import { LitElement, html } from 'lit'
import { customElement, state, query } from 'lit/decorators.js'
import '../components/app-header'
import { appStore } from '../state/store'
import { api } from '../services/api'
import { actions } from '../state/actions'
import { navigate } from '../router'
import { clearSession } from '../utils/session'
import { iconChevronRight, iconDownload, iconLogOut, iconSettings, iconUpload, iconUserCog } from '../utils/icons'

@customElement('page-account')
export class PageAccount extends LitElement {
  @state() private profile = appStore.getState().auth.profile
  @query('#backupFile') private backupFile?: HTMLInputElement
  private unsubscribe?: () => void

  createRenderRoot() { return this }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((s) => {
      this.profile = s.auth.profile
    })
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    super.disconnectedCallback()
  }

  // ─────── 备份 / 登出 ───────

  private async exportBackup() {
    try {
      const blob = await api.backup.export()
      const url  = URL.createObjectURL(blob)
      const a    = document.createElement('a')
      a.href = url
      a.download = `backup_${this.profile?.userId ?? 'user'}.json.gz`
      a.click()
      URL.revokeObjectURL(url)
      actions.addToast('备份已下载', 'success')
    } catch {
      actions.addToast('导出失败，请稍后重试', 'error')
    }
  }

  private async importBackup() {
    const file = this.backupFile?.files?.[0]
    if (!file) return
    try {
      const payload = await this.readBackupFile(file)
      await api.backup.import(payload)
      actions.addToast('备份已导入', 'success')
    } catch {
      actions.addToast('导入失败，请检查文件格式', 'error')
    } finally {
      if (this.backupFile) this.backupFile.value = ''
    }
  }

  private async logout() {
    try { await api.auth.logout() } catch { /* ignore */ }
    await clearSession({ redirectHome: true })
  }

  private async readBackupFile(file: File) {
    const isGzip = file.name.endsWith('.gz')
    if (isGzip && 'DecompressionStream' in window) {
      const stream = file.stream().pipeThrough(new DecompressionStream('gzip'))
      const text   = await new Response(stream).text()
      return JSON.parse(text)
    }
    return JSON.parse(await file.text())
  }

  // ─────── Render ───────

  render() {
    const nickname = this.profile?.nickname ?? '—'
    const email    = this.profile?.email ?? ''
    const avatarLetter = (nickname[0] ?? email[0] ?? '?').toUpperCase()

    return html`
      <div class="account-page">
        <app-header title="账户" back-href="/"></app-header>

        <div class="account-shell">
          <section class="account-hero">
            <div class="account-hero-main">
              <div class="account-avatar-circle">${avatarLetter}</div>
              <div class="account-hero-copy">
                <h1 class="account-hero-name">${nickname}</h1>
                <p class="account-hero-email">${email || '未绑定邮箱'}</p>
              </div>
            </div>
          </section>

          <article class="account-panel account-panel--prefs">
            <div class="account-panel-head">
              <h2 class="account-panel-title">设置与偏好</h2>
            </div>

            <div class="account-link-list">
              <button class="account-link-card" @click=${() => navigate('/account/settings')}>
                <span class="account-link-icon">${iconUserCog}</span>
                <span class="account-link-copy">
                  <span class="account-link-title">账户设置</span>
                  <span class="account-link-desc">查看昵称、邮箱和安全相关设置。</span>
                </span>
                <span class="account-link-tail">${iconChevronRight}</span>
              </button>

              <button class="account-link-card" @click=${() => navigate('/settings?from=account')}>
                <span class="account-link-icon">${iconSettings}</span>
                <span class="account-link-copy">
                  <span class="account-link-title">学习设置</span>
                  <span class="account-link-desc">调整词书、模式、外观、FSRS 参数和学习节奏。</span>
                </span>
                <span class="account-link-tail">${iconChevronRight}</span>
              </button>
            </div>
          </article>

          <article class="account-panel account-panel--data">
            <div class="account-panel-head">
              <h2 class="account-panel-title">数据工具</h2>
            </div>

            <div class="account-link-list">
              <button class="account-link-card" @click=${this.exportBackup}>
                <span class="account-link-icon">${iconDownload}</span>
                <span class="account-link-copy">
                  <span class="account-link-title">导出备份</span>
                  <span class="account-link-desc">下载当前账户的数据快照，便于迁移或存档。</span>
                </span>
                <span class="account-link-tail">${iconChevronRight}</span>
              </button>

              <label class="account-link-card account-link-card--label">
                <span class="account-link-icon">${iconUpload}</span>
                <span class="account-link-copy">
                  <span class="account-link-title">导入备份</span>
                  <span class="account-link-desc">支持 JSON 或 GZ 文件，导入后会更新本地数据。</span>
                </span>
                <span class="account-link-tail">${iconChevronRight}</span>
                <input id="backupFile" type="file" accept=".json,.gz" hidden @change=${this.importBackup} />
              </label>
            </div>
          </article>

          <section class="account-danger-panel">
            <div class="account-danger-copy">
              <h2 class="account-danger-title">退出当前登录</h2>
              <p class="account-danger-desc">清除本地令牌并返回首页，不会删除你的词书、学习进度和备份数据。</p>
            </div>

            <button class="account-danger-btn" @click=${this.logout}>
              <span class="account-danger-btn-icon">${iconLogOut}</span>
              <span class="account-danger-btn-label">退出</span>
            </button>
          </section>
        </div>
      </div>
    `
  }
}
