import { z } from 'zod'

export const env = z
  .object({
    VITE_API_URL: z.url().default('http://localhost:8081/api/v1'),
    VITE_GOOGLE_CLIENT_ID: z.string().default(''),
  })
  .parse(import.meta.env)
