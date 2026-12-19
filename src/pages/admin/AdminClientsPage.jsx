import { useEffect, useState } from 'react'
import { fetchAdminClients } from '../../utils/api'
import AdminUserStatusActions, { AccountStatusBadge } from '../../components/admin/AdminUserStatusActions'

function AdminClientsPage() {
  const [clients, setClients] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    setLoading(true)
    setError(null)

    fetchAdminClients()
      .then(({ data }) => setClients(Array.isArray(data) ? data : []))
      .catch(() => {
        setClients([])
        setError('Impossible de charger les clients.')
      })
      .finally(() => setLoading(false))
  }, [])

  return (
    <div>
      <h1 className="mb-4 text-2xl font-bold">Clients</h1>

      {loading && <p className="mb-4 text-sm text-gray-text">Chargement...</p>}
      {!loading && error && <p className="mb-4 text-sm text-gray-text">{error}</p>}

      <div className="overflow-x-auto rounded bg-white p-4 shadow-sm">
        <table className="w-full min-w-[850px] text-sm">
          <thead>
            <tr className="border-b text-left text-xs font-bold uppercase tracking-wider text-black-text">
              <th className="py-2 px-3">ID client</th>
              <th className="py-2 px-3">Nom et prénom</th>
              <th className="py-2 px-3">Email</th>
              <th className="py-2 px-3">Téléphone</th>
              <th className="py-2 px-3">Adresse</th>
              <th className="py-2 px-3">Ville</th>
              <th className="py-2 px-3">Commandes</th>
              <th className="py-2 px-3">Statut</th>
              <th className="py-2 px-3">Actions</th>
            </tr>
          </thead>
          <tbody>
            {clients.map((client) => (
              <tr key={client.id} className="border-t hover:bg-gray-bg/50 transition-colors">
                <td className="py-3 px-3 font-medium">{client.id}</td>
                <td className="py-3 px-3 font-semibold">{client.fullName || 'Non renseigné'}</td>
                <td className="py-3 px-3">{client.email || 'Non renseigné'}</td>
                <td className="py-3 px-3">{client.phone || 'Non renseigné'}</td>
                <td className="py-3 px-3">{client.address || 'Non renseigné'}</td>
                <td className="py-3 px-3">{client.city || 'Non renseigné'}</td>
                <td className="py-3 px-3 font-medium">{client.ordersCount ?? 0}</td>
                <td className="py-3 px-3" title={client.statusReason || undefined}>
                  <AccountStatusBadge status={client.status} />
                </td>
                <td className="py-3 px-3">
                  <AdminUserStatusActions
                    userId={client.userId}
                    status={client.status}
                    onStatusChanged={(status) => setClients((current) => current.map((item) =>
                      item.id === client.id ? { ...item, status, statusReason: null } : item))}
                  />
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

export default AdminClientsPage
