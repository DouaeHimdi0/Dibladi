import { useState } from 'react'
import { deleteAdminUser, reactivateAdminUser, suspendAdminUser } from '../../utils/api'

const buttonClassName = 'rounded px-2.5 py-1 text-xs font-medium disabled:opacity-50'

function AdminUserStatusActions({ userId, status = 'ACTIVE', onStatusChanged }) {
  const [loading, setLoading] = useState(false)

  async function runAction(action) {
    setLoading(true)
    try {
      const { data } = await action()
      onStatusChanged(data.status)
    } catch (error) {
      window.alert(error.response?.data?.error || 'Impossible de modifier le statut du compte.')
    } finally {
      setLoading(false)
    }
  }

  function suspend() {
    const reason = window.prompt('Motif de suspension :')
    if (!reason?.trim()) return
    if (!window.confirm('Confirmer la suspension de ce compte ?')) return
    runAction(() => suspendAdminUser(userId, reason.trim()))
  }

  function reactivate() {
    if (!window.confirm('Confirmer la réactivation de ce compte ?')) return
    runAction(() => reactivateAdminUser(userId))
  }

  function remove() {
    if (!window.confirm('Supprimer ce compte ? Cette action est définitive.')) return
    runAction(() => deleteAdminUser(userId))
  }

  if (!userId || status === 'DELETED') return null

  return (
    <div className="flex flex-wrap gap-2">
      {status === 'ACTIVE' ? (
        <button type="button" disabled={loading} onClick={suspend} className={`${buttonClassName} bg-amber-100 text-amber-800`}>
          Suspendre
        </button>
      ) : (
        <button type="button" disabled={loading} onClick={reactivate} className={`${buttonClassName} bg-green-100 text-green-800`}>
          Réactiver
        </button>
      )}
      <button type="button" disabled={loading} onClick={remove} className={`${buttonClassName} bg-red-100 text-red-800`}>
        Supprimer
      </button>
    </div>
  )
}

export function AccountStatusBadge({ status = 'ACTIVE' }) {
  const label = {
    ACTIVE: 'Actif',
    SUSPENDED: 'Suspendu',
    DELETED: 'Supprimé',
  }[status] || status
  const style = {
    ACTIVE: 'bg-green-100 text-green-700',
    SUSPENDED: 'bg-amber-100 text-amber-800',
    DELETED: 'bg-gray-200 text-gray-700',
  }[status] || 'bg-gray-100 text-gray-700'

  return <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${style}`}>{label}</span>
}

export default AdminUserStatusActions
