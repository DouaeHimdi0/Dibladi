import { Navigate } from 'react-router-dom'
import useAuth from '../hooks/useAuth'


function ProtectedRoute({ children, requiredRole }) {
  const { isAuthenticated, currentUser } = useAuth()
  const normalizedUserRole = String(currentUser?.role ?? '').toUpperCase()
  const normalizedRequiredRole = String(requiredRole ?? '').toUpperCase()

  if (!isAuthenticated || !currentUser?.token || normalizedUserRole !== normalizedRequiredRole) {
    return <Navigate to="/connexion" replace />
  }

  return children
}

export default ProtectedRoute
