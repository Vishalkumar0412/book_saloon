import { GoogleLogin, GoogleOAuthProvider } from '@react-oauth/google'
import { useState } from 'react'
import { Link } from 'react-router'
import { mobileFormSchema, otpFormSchema, useGoogleLogin, useOtpLogin, useSendOtp } from '../auth/queries'
import { AuthCard } from '../components/AuthCard'
import { ErrorAlert } from '../components/ErrorAlert'
import { Field } from '../components/Field'
import { SubmitButton } from '../components/SubmitButton'
import { env } from '../lib/env'
import { useTheme } from '../lib/theme'
import { useZodForm } from '../lib/form'

export function LoginPage() {
  const [mobileNumber, setMobileNumber] = useState<string | null>(null)
  return (
    <AuthCard title={mobileNumber ? 'Enter OTP' : 'Log in or sign up'}>
      {mobileNumber ? (
        <OtpForm mobileNumber={mobileNumber} onChangeNumber={() => setMobileNumber(null)} />
      ) : (
        <>
          <MobileForm onSent={setMobileNumber} />
          {env.VITE_GOOGLE_CLIENT_ID && <GoogleButton clientId={env.VITE_GOOGLE_CLIENT_ID} />}
          <Link to="/admin/login" className="link text-center text-sm">
            Admin login
          </Link>
        </>
      )}
    </AuthCard>
  )
}

function MobileForm({ onSent }: { onSent: (mobileNumber: string) => void }) {
  const sendOtp = useSendOtp()
  const { formProps, errorFor } = useZodForm(mobileFormSchema, sendOtp.error, (values) =>
    sendOtp.mutate(values, { onSuccess: () => onSent(values.mobileNumber) }),
  )
  return (
    <form {...formProps} className="grid gap-4">
      <ErrorAlert error={sendOtp.error} />
      <Field
        label="Mobile number"
        name="mobileNumber"
        prefix="+91"
        type="tel"
        inputMode="numeric"
        autoComplete="tel-national"
        maxLength={10}
        error={errorFor('mobileNumber')}
      />
      <SubmitButton pending={sendOtp.isPending}>Send OTP</SubmitButton>
    </form>
  )
}

function OtpForm({ mobileNumber, onChangeNumber }: { mobileNumber: string; onChangeNumber: () => void }) {
  const login = useOtpLogin()
  const resend = useSendOtp()
  const { formProps, errorFor } = useZodForm(otpFormSchema, login.error, ({ otp }) =>
    login.mutate({ mobileNumber, otp }),
  )
  return (
    <form {...formProps} className="grid gap-4">
      <p className="text-sm">
        Sent to {mobileNumber}.{' '}
        <button type="button" className="link" onClick={onChangeNumber}>
          Change number
        </button>
      </p>
      <ErrorAlert error={resend.error ?? login.error} />
      <Field
        label="4-digit OTP"
        name="otp"
        inputMode="numeric"
        autoComplete="one-time-code"
        maxLength={4}
        autoFocus
        error={errorFor('otp')}
      />
      <SubmitButton pending={login.isPending}>Log in</SubmitButton>
      <button
        type="button"
        className="btn btn-ghost btn-sm"
        disabled={resend.isPending}
        onClick={() => {
          login.reset()
          resend.mutate({ mobileNumber })
        }}
      >
        {resend.isSuccess ? 'OTP sent again' : 'Resend OTP'}
      </button>
    </form>
  )
}

function GoogleButton({ clientId }: { clientId: string }) {
  const login = useGoogleLogin()
  const [failed, setFailed] = useState(false)
  const { isDark } = useTheme()
  return (
    <GoogleOAuthProvider clientId={clientId}>
      <div className="divider my-0">or</div>
      <ErrorAlert error={failed ? new Error('Google login failed. Please try again.') : login.error} />
      {/* Google's frame gets a white background if its color scheme differs from the page */}
      <div className="flex justify-center scheme-light">
        <GoogleLogin
          theme={isDark ? 'filled_black' : 'outline'}
          onSuccess={({ credential }) => {
            setFailed(!credential)
            if (credential) login.mutate({ idToken: credential })
          }}
          onError={() => setFailed(true)}
        />
      </div>
    </GoogleOAuthProvider>
  )
}
