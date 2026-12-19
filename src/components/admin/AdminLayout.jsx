import { Link, useLocation, useNavigate } from 'react-router-dom'
import { LogOut, LayoutDashboard, Users, ShoppingBag, Truck, Tag, Store, Search, Menu, X } from 'lucide-react'
import useAuth from '../../hooks/useAuth'
import { useEffect, useState } from 'react'

function SidebarLink({ to, icon: Icon, children, onNavigate }) {
  const location = useLocation()
  const active = location.pathname === to

  return (
    <Link
      to={to}
      onClick={onNavigate}
      className={`flex items-center gap-3 px-3 py-2 rounded-md text-sm ${
        active ? 'bg-[#B30808] text-white' : 'text-[#D1D1D1] hover:bg-white/10'
      }`}
    >
      <Icon size={18} />
      <span>{children}</span>
    </Link>
  )
}

function AdminLayout({ children }) {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const [search, setSearch] = useState('')
  const [sidebarOpen, setSidebarOpen] = useState(false)

  useEffect(() => {
    if (!sidebarOpen) return undefined

    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    function handleKeyDown(event) {
      if (event.key === 'Escape') setSidebarOpen(false)
    }

    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      document.removeEventListener('keydown', handleKeyDown)
    }
  }, [sidebarOpen])

  function handleLogout() {
    logout()
    navigate('/connexion')
  }

  function onSearchSubmit(e) {
    e.preventDefault()
    const q = search.trim()
    if (!q) return

    // client:<id> -> open client detail
    const clientMatch = q.match(/^\s*(?:client:|c:)\s*(\d+)$/i)
    if (clientMatch) {
      const id = clientMatch[1]
      navigate(`/admin/clients/${id}`)
      return
    }

    // If looks like an order number (contains dash or letters), search by orderNumber
    if (/\D/.test(q) && q.includes('-')) {
      navigate(`/admin/commandes?orderNumber=${encodeURIComponent(q)}`)
      return
    }

    // If purely numeric -> treat as orderId
    if (/^\d+$/.test(q)) {
      navigate(`/admin/commandes?orderId=${q}`)
      return
    }

    // Fallback: keep existing vendor search behavior
    navigate(`/admin/vendeurs?search=${encodeURIComponent(q)}`)
  }

  const closeSidebar = () => setSidebarOpen(false)

  return (
    <div className="min-h-screen w-full">
      {sidebarOpen && (
        <button
          type="button"
          className="fixed inset-0 z-40 bg-black/50 lg:hidden"
          onClick={closeSidebar}
          aria-label="Fermer le menu d’administration"
        />
      )}

      <aside
        id="admin-sidebar"
        role={sidebarOpen ? 'dialog' : undefined}
        aria-modal={sidebarOpen ? true : undefined}
        className={`fixed inset-y-0 left-0 z-50 flex w-[min(84vw,280px)] flex-col justify-between overflow-y-auto bg-[#1A1A1A] text-white transition-transform duration-200 lg:w-[240px] lg:translate-x-0 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div>
          <div className="flex items-start justify-between gap-3 p-4">
            <div>
              <div className="text-2xl font-extrabold text-[#B30808]" style={{ fontFamily: 'Nunito, sans-serif' }}>
                Dibladi
              </div>
              <div className="text-xs text-[#BFBFBF] mt-1">Administration</div>
            </div>
            <button
              type="button"
              onClick={closeSidebar}
              className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded text-white hover:bg-white/10 focus-visible:outline focus-visible:outline-2 focus-visible:outline-white lg:hidden"
              aria-label="Fermer le menu"
            >
              <X size={20} aria-hidden="true" />
            </button>
          </div>

          <nav className="mt-6 flex flex-col gap-2 px-3">
            <SidebarLink to="/admin/dashboard" icon={LayoutDashboard} onNavigate={closeSidebar}>Dashboard</SidebarLink>
            <SidebarLink to="/admin/vendeurs" icon={Users} onNavigate={closeSidebar}>Vendeurs</SidebarLink>
            <SidebarLink to="/admin/clients" icon={Users} onNavigate={closeSidebar}>Clients</SidebarLink>
            <SidebarLink to="/admin/commandes" icon={ShoppingBag} onNavigate={closeSidebar}>Commandes</SidebarLink>
            <SidebarLink to="/admin/livraisons" icon={Truck} onNavigate={closeSidebar}>Livraisons</SidebarLink>
            <SidebarLink to="/admin/categories" icon={Tag} onNavigate={closeSidebar}>Catégories</SidebarLink>
            <SidebarLink to="/admin/demandes" icon={Store} onNavigate={closeSidebar}>Demandes vendeurs</SidebarLink>
          </nav>
        </div>

        <div className="p-4">
          <button onClick={() => { closeSidebar(); handleLogout() }} className="flex items-center gap-2 text-[#B30808]">
            <LogOut size={16} /> Déconnexion
          </button>
        </div>
      </aside>

      <main className="min-h-screen w-full min-w-0 overflow-x-hidden bg-[#F5F5F5] lg:ml-[240px] lg:w-[calc(100%-240px)]">
        <div className="flex flex-wrap items-center gap-3 border-b border-gray-200 bg-white p-3 sm:p-4">
          <button
            type="button"
            onClick={() => setSidebarOpen(true)}
            className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded border border-gray-200 text-[#1A1A1A] hover:bg-gray-100 focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#B30808] lg:hidden"
            aria-label="Ouvrir le menu d’administration"
            aria-expanded={sidebarOpen}
            aria-controls="admin-sidebar"
          >
            <Menu size={20} aria-hidden="true" />
          </button>
          <form onSubmit={onSearchSubmit} className="min-w-0 max-w-md flex-1">
            <label className="relative block">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={16} />
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Rechercher un vendeur par ID..."
                className="w-full pl-9 pr-3 py-2 rounded border border-[#E0E0E0]"
              />
            </label>
          </form>
        </div>

        <div className="min-w-0 p-3 sm:p-6">{children}</div>
      </main>
    </div>
  )
}

export default AdminLayout
