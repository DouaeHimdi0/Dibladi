import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import BrandLogo from '../components/BrandLogo'
import { resetPassword } from '../utils/api'

const inputClassName =
  'mt-1 h-11 w-full rounded-lg border border-gray-border bg-gray-bg px-3 text-sm text-black-text outline-none transition-colors duration-200 focus:border-red-main'

function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') || ''
  const [password, setPassword] = useState('')
  const [confirmation, setConfirmation] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setMessage('')
    if (!token) {
      setError('Le lien de réinitialisation est invalide ou expiré.')
      return
    }
    if (password !== confirmation) {
      setError('Les deux mots de passe ne correspondent pas.')
      return
    }
    if (password.length < 8 || !/\p{L}/u.test(password) || !/\d/.test(password)) {
      setError('Le mot de passe doit contenir au moins 8 caractères, avec des lettres et des chiffres.')
      return
    }

    setLoading(true)
    try {
      const { data } = await resetPassword(token, password)
      setMessage(data.message || 'Votre mot de passe a été modifié.')
      setPassword('')
      setConfirmation('')
    } catch (requestError) {
      setError(requestError.response?.data?.error || requestError.response?.data?.detail
        || 'Le lien de réinitialisation est invalide ou expiré.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-off-white px-4 py-10 text-black-text">
      <div className="w-full max-w-[520px] rounded-2xl border border-gray-border bg-white px-6 py-8 sm:px-8 sm:py-10">
        <div className="mb-8 flex justify-center">
          <BrandLogo className="shrink-0" textClassName="brand-logo text-[28px] text-red-main" />
        </div>
        <h1 className="text-center text-2xl font-bold">Nouveau mot de passe</h1>
        <p className="mt-2 text-center text-sm text-gray-text">
          Choisissez un mot de passe d’au moins 8 caractères contenant des lettres et des chiffres.
        </p>
        <form className="mt-6 space-y-4" onSubmit={handleSubmit}>
          <label className="block">
            <span className="text-sm font-medium">Nouveau mot de passe</span>
            <input
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              autoComplete="new-password"
              required
              className={inputClassName}
            />
          </label>
          <label className="block">
            <span className="text-sm font-medium">Confirmer le mot de passe</span>
            <input
              type="password"
              value={confirmation}
              onChange={(event) => setConfirmation(event.target.value)}
              autoComplete="new-password"
              required
              className={inputClassName}
            />
          </label>
          {message && <p role="status" className="text-sm text-green-700">{message}</p>}
          {error && <p role="alert" className="text-sm text-red-main">{error}</p>}
          <button
            type="submit"
            disabled={loading}
            className="h-11 w-full rounded-lg bg-red-main text-sm font-medium text-white transition-colors hover:bg-red-dark disabled:opacity-60"
          >
            {loading ? 'Modification...' : 'Modifier mon mot de passe'}
          </button>
        </form>
        <p className="mt-6 text-center text-sm">
          <Link to="/connexion" className="font-medium text-red-main hover:text-red-dark">Retour à la connexion</Link>
        </p>
      </div>
    </main>
  )
}

export default ResetPasswordPage
