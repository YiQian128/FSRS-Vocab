import { api } from '../services/api'
import type { UserWordStatus, WordListItemResp, WordListSort, WordSearchResp, WordSearchView } from '../types'

const COMPAT_PAGE_SIZE = 200

const LEARNING_STATUSES = new Set<UserWordStatus>(['LEARNING', 'RELEARNING'])
const STABLE_REVIEW_STATUSES = new Set<UserWordStatus>(['REVIEW'])

const RETENTION_RANK: Record<UserWordStatus, number> = {
  NEW: 1,
  LEARNING: 2,
  RELEARNING: 3,
  REVIEW: 4,
  SUSPENDED: 5
}

const compareDueAtAsc = (left: string | null, right: string | null) => {
  if (!left && !right) return 0
  if (!left) return 1
  if (!right) return -1
  return new Date(left).getTime() - new Date(right).getTime()
}

const compareDueAtDesc = (left: string | null, right: string | null) => {
  if (!left && !right) return 0
  if (!left) return 1
  if (!right) return -1
  return new Date(right).getTime() - new Date(left).getTime()
}

export const filterWordItemsByView = (items: WordListItemResp[], view: WordSearchView) => {
  if (view === 'NEW') {
    return items.filter((item) => item.userStatus === 'NEW')
  }
  if (view === 'REVIEW') {
    return items.filter((item) => STABLE_REVIEW_STATUSES.has(item.userStatus))
  }
  if (view === 'LEARNING') {
    return items.filter((item) => LEARNING_STATUSES.has(item.userStatus))
  }
  return items
}

export const sortWordItems = (items: WordListItemResp[], sort: WordListSort) => {
  const ordered = [...items]
  if (sort === 'RETENTION') {
    ordered.sort((left, right) => {
      const rankGap = RETENTION_RANK[right.userStatus] - RETENTION_RANK[left.userStatus]
      if (rankGap !== 0) return rankGap
      const dueGap = compareDueAtDesc(left.dueAt, right.dueAt)
      if (dueGap !== 0) return dueGap
      return left.seqNo - right.seqNo
    })
    return ordered
  }
  if (sort === 'DUE_AT') {
    ordered.sort((left, right) => {
      const dueGap = compareDueAtAsc(left.dueAt, right.dueAt)
      if (dueGap !== 0) return dueGap
      return left.seqNo - right.seqNo
    })
    return ordered
  }
  ordered.sort((left, right) => left.seqNo - right.seqNo)
  return ordered
}

export const fetchAllWordbookItems = async (wordbookId: number) => {
  const firstPage = await api.words.search({
    wordbookId,
    view: 'ALL',
    sort: 'SEQUENCE',
    page: 1,
    pageSize: COMPAT_PAGE_SIZE
  })

  const totalPages = Math.max(firstPage.totalPages, 1)
  if (totalPages === 1) {
    return firstPage.items
  }

  const remainingPages = await Promise.all(
    Array.from({ length: totalPages - 1 }, (_, index) =>
      api.words.search({
        wordbookId,
        view: 'ALL',
        sort: 'SEQUENCE',
        page: index + 2,
        pageSize: COMPAT_PAGE_SIZE
      })
    )
  )

  return [firstPage, ...remainingPages].flatMap((response) => response.items)
}

export const buildCompatWordSearch = async (
  wordbookId: number,
  view: Extract<WordSearchView, 'LEARNING' | 'REVIEW'>,
  sort: WordListSort,
  page: number,
  pageSize: number
): Promise<WordSearchResp> => {
  const allItems = await fetchAllWordbookItems(wordbookId)
  const filteredItems = filterWordItemsByView(allItems, view)
  const orderedItems = sortWordItems(filteredItems, sort)
  const totalWords = orderedItems.length
  const totalPages = Math.max(Math.ceil(totalWords / pageSize), 1)
  const safePage = Math.min(Math.max(page, 1), totalPages)
  const start = (safePage - 1) * pageSize

  return {
    wordbookId,
    view,
    sort,
    page: safePage,
    pageSize,
    totalPages,
    totalWords,
    items: orderedItems.slice(start, start + pageSize)
  }
}

export const summarizeWordbookItems = (items: WordListItemResp[]) => ({
  newCount: filterWordItemsByView(items, 'NEW').length,
  learningCount: filterWordItemsByView(items, 'LEARNING').length,
  masteredCount: filterWordItemsByView(items, 'REVIEW').length
})
