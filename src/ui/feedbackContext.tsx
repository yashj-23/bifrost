// How UI primitives reach the one Feedback instance (TECH-DESIGN §7) without importing the store or platform.
import { createContext, useContext } from 'react'
import type { Feedback } from '../feedback/feedback'
import { silentFeedback } from '../feedback/silent'

const FeedbackContext = createContext<Feedback>(silentFeedback)

export const FeedbackProvider = FeedbackContext.Provider

export function useFeedback(): Feedback {
  return useContext(FeedbackContext)
}
