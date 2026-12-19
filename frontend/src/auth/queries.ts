import { useMutation, useQueryClient } from '@tanstack/react-query'
import { z } from 'zod'
import { api } from '../lib/api'
import { sessionSchema, setSession } from './session'

export const mobileFormSchema = z.object({
  mobileNumber: z
    .string()
    .trim()
    .regex(/^[6-9]\d{9}$/, 'Enter a valid 10-digit mobile number')
    .transform((digits) => `+91${digits}`),
})

export const otpFormSchema = z.object({
  otp: z.string().trim().regex(/^\d{4}$/, 'Enter the 4-digit OTP'),
})

export const adminFormSchema = z.object({
  email: z.string().trim().pipe(z.email('Enter a valid email')),
  password: z.string().min(1, 'Enter your password').max(72, 'Password is too long'),
})

export function useSendOtp() {
  return useMutation({
    mutationFn: (body: { mobileNumber: string }) =>
      api('/auth/otp/send', z.null(), { method: 'POST', body, auth: false }),
  })
}

export const useOtpLogin = () => useLogin<{ mobileNumber: string; otp: string }>('/auth/otp/verify')
export const useGoogleLogin = () => useLogin<{ idToken: string }>('/auth/google')
export const useAdminLogin = () => useLogin<z.infer<typeof adminFormSchema>>('/auth/admin/login')

function useLogin<Body>(path: string) {
  return useMutation({
    mutationFn: (body: Body) => api(path, sessionSchema, { method: 'POST', body, auth: false }),
    // GuestOnly sees the new session and leaves the login page
    onSuccess: setSession,
  })
}

export function useLogout() {
  const queryClient = useQueryClient()
  return () => {
    setSession(null)
    // So the next user on this browser never sees this user's data
    queryClient.clear()
  }
}
