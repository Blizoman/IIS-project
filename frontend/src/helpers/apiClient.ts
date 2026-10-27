/**
 * @description Shared axios instance for all backend calls and the generic paged response type.
 */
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
