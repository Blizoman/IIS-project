import axios from 'axios'

/** Shared axios instance */
export const api = axios.create({ baseURL: '/api', withCredentials: true })

/** Backend `Page<T>` response */
export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

/** Big page so client-side LIVE/RECENT/FUTURE sorting sees every row */
export const ALL_PAGE_SIZE = 40
