import { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import {
  ChevronDown,
  CheckCircle,
  LogOut,
  Search,
  ShoppingCart,
  Store,
  User,
  X,
  Tag,
  Loader2,
  Menu,
} from 'lucide-react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import BrandLogo from './BrandLogo'
import useCart from '../hooks/useCart'
import useAuth from '../hooks/useAuth'
import { fetchCategories, fetchParentCategories, globalSearch } from '../utils/api'
import { changeLanguage, getSavedLanguage } from '../utils/googleTranslate'
import frFlag from '../assets/flags/fr.png'
import maFlag from '../assets/flags/ma.png'
import enFlag from '../assets/flags/en.png'

const CATEGORY_ORDER = [
  'artisanat-terroir',
  'mode-vetements',
  'beaute-bien-etre',
  'bijoux-sacs-accessoires',
  'chaussures',
  'maison-lifestyle',
]

const languageOptions = [
  { code: 'FR', label: 'Français', flag: frFlag },
  { code: 'AR', label: 'العربية', flag: maFlag },
  { code: 'EN', label: 'English', flag: enFlag },
]

// TODO: brancher react-i18next pour la traduction réelle
// lors de l'intégration backend Spring Boot

function getUserDisplayName(user) {
  if (user.name) {
    const firstName = user.name.trim().split(/\s+/)[0]
    if (firstName) {
      return firstName
    }
  }

  const localPart = user.email.split('@')[0]
  return localPart.length > 14 ? `${localPart.slice(0, 14)}…` : localPart
}

function RoleBadge({ role }) {
  if (role === 'VENDOR') {
    return (
      <span className="rounded border border-red-main bg-red-light px-1.5 py-0.5 text-[11px] font-medium leading-none text-red-main">
        Vendeur
      </span>
    )
  }

  if (role === 'ADMIN') {
    return (
      <span className="rounded border border-red-main bg-red-light px-1.5 py-0.5 text-[11px] font-medium leading-none text-red-main">
        Admin
      </span>
    )
  }

  return (
    <span className="rounded border border-gray-border bg-gray-bg px-1.5 py-0.5 text-[11px] font-medium leading-none text-gray-text">
      Client
    </span>
  )
}

function useIsPhone() {
  const query = '(max-width: 639px)'
  const [isPhone, setIsPhone] = useState(() =>
    typeof window !== 'undefined' ? window.matchMedia(query).matches : false,
  )

  useEffect(() => {
    if (typeof window === 'undefined') return undefined

    const mediaQuery = window.matchMedia(query)
    const handleChange = (event) => setIsPhone(event.matches)
    mediaQuery.addEventListener('change', handleChange)

    return () => mediaQuery.removeEventListener('change', handleChange)
  }, [])

  return isPhone
}

function SearchBar({
  query,
  onQueryChange,
  onSubmit,
  isSearching,
  showResults,
  results,
  containerRef,
  onSelectResult,
  placeholder = 'Rechercher des produits marocains...',
  autoFocus = false,
  className = '',
}) {
  return (
    <div ref={containerRef} className={`static min-w-0 sm:relative ${className}`}>
      <form onSubmit={(event) => { event.preventDefault(); onSubmit() }}>
        <label className="relative block min-w-0">
          <Search size={18} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-red-main sm:left-3" aria-hidden="true" />
          <input
            type="search"
            placeholder={placeholder}
            value={query}
            onChange={(event) => onQueryChange(event.target.value)}
            autoFocus={autoFocus}
            className="h-10 w-full min-w-0 rounded-lg border border-gray-border bg-gray-bg pl-9 pr-8 text-base text-black-text outline-none transition-colors placeholder:text-gray-text focus-visible:border-red-main focus-visible:ring-2 focus-visible:ring-red-main/30 sm:h-11 sm:pl-10 sm:pr-10 sm:text-sm"
          />
          {isSearching && <Loader2 size={16} className="pointer-events-none absolute right-2 top-1/2 -translate-y-1/2 animate-spin text-gray-text sm:right-3" aria-label="Recherche en cours" />}
        </label>
      </form>
      {showResults && query.length >= 2 && (
        <div className="absolute left-2 right-2 top-full z-[70] mt-1 max-h-80 overflow-y-auto rounded-xl border border-gray-border bg-white shadow-[0_8px_24px_rgba(0,0,0,0.12)] sm:left-0 sm:right-0 sm:mt-2">
          {results?.products?.map((product) => (
            <button key={`product-${product.id}`} type="button" onClick={() => onSelectResult(`/produit/${product.id}`)} className="flex min-h-11 w-full items-center gap-3 px-4 py-2.5 text-left hover:bg-red-light focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">
              <span className="min-w-0 flex-1 truncate text-sm font-semibold">{product.name}</span>
              <span className="shrink-0 text-sm text-red-main">{product.price} MAD</span>
            </button>
          ))}
          {results?.categories?.map((category) => (
            <button key={`category-${category.id}`} type="button" onClick={() => onSelectResult(`/categorie/${category.slug}`)} className="flex min-h-11 w-full items-center gap-3 px-4 py-2.5 text-left hover:bg-red-light focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">
              <Tag size={16} className="shrink-0 text-red-main" />
              <span className="min-w-0 truncate text-sm">{category.name}</span>
            </button>
          ))}
          {results?.vendors?.map((vendor) => (
            <button key={`vendor-${vendor.id}`} type="button" onClick={() => onSelectResult(`/boutique/${vendor.vendorId}`)} className="flex min-h-11 w-full items-center gap-3 px-4 py-2.5 text-left hover:bg-red-light focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">
              <Store size={16} className="shrink-0 text-red-main" />
              <span className="min-w-0 truncate text-sm">{vendor.shopName}</span>
            </button>
          ))}
          {!isSearching && !results?.products?.length && !results?.categories?.length && !results?.vendors?.length && (
            <p className="px-4 py-5 text-center text-sm text-gray-text">Aucun résultat pour « {query} »</p>
          )}
          <button type="button" onClick={onSubmit} className="flex min-h-11 w-full items-center justify-center bg-red-light px-3 py-2 text-center text-sm font-semibold text-red-main hover:bg-red-main hover:text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">
            Voir tous les résultats
          </button>
        </div>
      )}
    </div>
  )
}

function categoryFromPathSlug(slug, categories) {
  const category = categories.find((item) => item.slug === slug)

  if (category) {
    return category.name
  }

  return categories.find((item) => item.subcategories?.some((subcategory) => subcategory.slug === slug))?.name ?? null
}

function Header() {
  const navigate = useNavigate()
  const location = useLocation()
  const isPhone = useIsPhone()
  const [isLanguageOpen, setIsLanguageOpen] = useState(false)
  const [mobileSearchOpen, setMobileSearchOpen] = useState(false)
  const [selectedLanguage, setSelectedLanguage] = useState(() => getSavedLanguage().toUpperCase())
  const { cartCount } = useCart()
  const { currentUser, isAuthenticated, logout } = useAuth()
  const languageRef = useRef(null)
  const [categories, setCategories] = useState([])
  const [categoriesLoading, setCategoriesLoading] = useState(true)
  const [openCategoryId, setOpenCategoryId] = useState(null)
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const categoryNavRef = useRef(null)
  const categoryScrollRef = useRef(null)
  const categoryButtonRefs = useRef({})
  const categorySubmenuRef = useRef(null)
  const [submenuLeft, setSubmenuLeft] = useState(0)
  const mobileMenuRef = useRef(null)
  const mobileMenuButtonRef = useRef(null)
  const headerRef = useRef(null)
  const mobileSearchContainerRef = useRef(null)

  const [searchQuery, setSearchQuery] = useState('')
  const [searchResults, setSearchResults] = useState(null)
  const [isSearching, setIsSearching] = useState(false)
  const [showResults, setShowResults] = useState(false)
  const searchContainerRef = useRef(null)
  const searchTimeoutRef = useRef(null)

  useEffect(() => {
    setCategoriesLoading(true)

    Promise.all([fetchParentCategories(), fetchCategories()])
      .then(([parents, { data: childCategories }]) => {
        const childrenByParentId = new Map()
        ;(Array.isArray(childCategories) ? childCategories : []).forEach((category) => {
          if (category.isActive === false || category.parentCategoryId == null) return
          const parentId = String(category.parentCategoryId)
          const children = childrenByParentId.get(parentId) || []
          children.push(category)
          childrenByParentId.set(parentId, children)
        })

        setCategories((Array.isArray(parents) ? parents : []).map((parent) => {
          const nested = Array.isArray(parent.subcategories) ? parent.subcategories : []
          const fetched = childrenByParentId.get(String(parent.id)) || []
          const byId = new Map([...fetched, ...nested].map((category) => [String(category.id), category]))
          const subcategories = [...byId.values()]
            .filter((category) => category.isActive !== false)
            .sort((a, b) => (a.displayOrder ?? a.id ?? 0) - (b.displayOrder ?? b.id ?? 0))

          return { ...parent, subcategories }
        }))
      })
      .catch(() => setCategories([]))
      .finally(() => setCategoriesLoading(false))
  }, [])

  function handleLanguageChange(code) {
    setSelectedLanguage(code.toUpperCase())
    changeLanguage(code)
    setIsLanguageOpen(false)
    window.setTimeout(() => window.location.reload(), 50)
  }

  const activeCategories = useMemo(() => {
    const active = categories.filter((category) => category.isActive !== false)
    return active.sort((a, b) => {
      const aOrder = CATEGORY_ORDER.indexOf(a.slug)
      const bOrder = CATEGORY_ORDER.indexOf(b.slug)
      if (aOrder >= 0 || bOrder >= 0) {
        if (aOrder < 0) return 1
        if (bOrder < 0) return -1
        if (aOrder !== bOrder) return aOrder - bOrder
      }
      return (a.displayOrder ?? a.id ?? 0) - (b.displayOrder ?? b.id ?? 0)
    })
  }, [categories])

  const activeCategory = useMemo(() => {
    const match = location.pathname.match(/^\/categorie\/([^/]+)$/)

    if (!match) {
      return null
    }

    return categoryFromPathSlug(decodeURIComponent(match[1]), activeCategories)
  }, [location.pathname, activeCategories])

  function submitSearch() {
    const query = searchQuery.trim()
    if (!query) return

    if (currentUser?.role === 'CLIENT') {
      navigate(/^\d+$/.test(query) ? `/boutique/${query}` : `/mes-commandes?q=${encodeURIComponent(query)}`)
    } else {
      navigate(`/recherche?q=${encodeURIComponent(query)}`)
    }
    setShowResults(false)
    setMobileMenuOpen(false)
    setMobileSearchOpen(false)
  }

  useEffect(() => {
    function handleOutsideClick(event) {
      if (languageRef.current && !languageRef.current.contains(event.target)) {
        setIsLanguageOpen(false)
      }
      if (!searchContainerRef.current?.contains(event.target) && !mobileSearchContainerRef.current?.contains(event.target)) {
        setShowResults(false)
      }
      const insideCategoryMenu = categoryNavRef.current?.contains(event.target)
        || mobileMenuRef.current?.contains(event.target)
        || mobileMenuButtonRef.current?.contains(event.target)
      if (!insideCategoryMenu) {
        setOpenCategoryId(null)
        setMobileMenuOpen(false)
      }
    }

    document.addEventListener('pointerdown', handleOutsideClick)
    return () => {
      document.removeEventListener('pointerdown', handleOutsideClick)
    }
  }, [])

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === 'Escape') {
        setIsLanguageOpen(false)
        setShowResults(false)
        setOpenCategoryId(null)
        setMobileMenuOpen(false)
        setMobileSearchOpen(false)
      }
    }
    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('keydown', handleKeyDown)
    }
  }, [])

  useLayoutEffect(() => {
    if (openCategoryId == null) return

    const nav = categoryNavRef.current
    const button = categoryButtonRefs.current[openCategoryId]
    const submenu = categorySubmenuRef.current
    if (!nav || !button || !submenu) return

    const navRect = nav.getBoundingClientRect()
    const buttonRect = button.getBoundingClientRect()
    const submenuWidth = submenu.getBoundingClientRect().width
    const maxLeft = Math.max(0, nav.clientWidth - submenuWidth)
    setSubmenuLeft(Math.max(0, Math.min(buttonRect.left - navRect.left, maxLeft)))
  }, [openCategoryId])

  useEffect(() => {
    function handleResize() {
      setOpenCategoryId(null)
    }

    window.addEventListener('resize', handleResize)
    return () => window.removeEventListener('resize', handleResize)
  }, [])

  useEffect(() => {
    if (searchQuery.length < 2) {
      setShowResults(false)
      setSearchResults(null)
      return
    }

    if (searchTimeoutRef.current) {
      clearTimeout(searchTimeoutRef.current)
    }

    setIsSearching(true)
    setShowResults(true)

    searchTimeoutRef.current = setTimeout(() => {
      globalSearch(searchQuery)
        .then(({ data }) => setSearchResults(data))
        .catch(() => setSearchResults(null))
        .finally(() => setIsSearching(false))
    }, 300)

    return () => clearTimeout(searchTimeoutRef.current)
  }, [searchQuery])

  useEffect(() => {
    setShowResults(false)
    setSearchQuery('')
    setIsLanguageOpen(false)
    setOpenCategoryId(null)
    setMobileMenuOpen(false)
    setMobileSearchOpen(false)
  }, [location.pathname])

  return (
    <header ref={headerRef} className="sticky top-0 z-[70] isolate w-full overflow-visible bg-white">
      <div className="relative z-30 w-full overflow-visible border-b border-gray-border bg-white">
        <div className="mx-auto flex min-h-[60px] w-full max-w-screen-xl min-w-0 flex-nowrap items-center gap-1.5 px-3 sm:min-h-[72px] sm:gap-2 sm:px-4 lg:min-h-[76px] lg:gap-3">
          <BrandLogo className="min-w-0 shrink-0" imageClassName="!h-10 sm:!h-12 lg:!h-14" />

          <SearchBar
            query={searchQuery}
            onQueryChange={setSearchQuery}
            onSubmit={submitSearch}
            isSearching={isSearching}
            showResults={showResults}
            results={searchResults}
            containerRef={searchContainerRef}
            onSelectResult={(path) => { navigate(path); setShowResults(false) }}
            placeholder={isPhone ? 'Rechercher...' : 'Rechercher des produits marocains...'}
            className="hidden min-w-[96px] flex-1 min-[380px]:block sm:min-w-[200px] lg:max-w-[34rem]"
          />

          <div className="hidden min-w-0 shrink-0 items-center gap-2 lg:flex">
              <div className="relative" ref={languageRef}>
                <button
                  type="button"
                  onClick={() => setIsLanguageOpen((open) => !open)}
                  aria-expanded={isLanguageOpen}
                  className="flex min-h-11 shrink-0 items-center gap-2 rounded-[8px] border border-[#E0E0E0] bg-transparent px-3 py-1.5 text-sm text-[#1A1A1A] transition-colors duration-200 hover:border-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main"
                >
                  <span className="flex items-center gap-2">
                    <img
                      src={languageOptions.find((l) => l.code === selectedLanguage)?.flag}
                      alt={languageOptions.find((l) => l.code === selectedLanguage)?.label}
                      style={{ width: 20, height: 14, objectFit: 'cover', borderRadius: 3 }}
                    />
                    <span className="font-medium">{selectedLanguage}</span>
                  </span>
                  <ChevronDown size={16} className="text-red-main" aria-hidden="true" />
                </button>

                {isLanguageOpen && (
                  <div
                    className="language-dropdown absolute right-0 top-full z-[60] mt-2 w-max min-w-[180px] max-w-[calc(100vw-1.5rem)] overflow-hidden rounded-[10px] border bg-white"
                    style={{ borderColor: '#E0E0E0', boxShadow: '0 8px 24px rgba(0,0,0,0.12)' }}
                    onClick={(e) => e.stopPropagation()}
                  >
                    {languageOptions.map((option) => {
                      const active = selectedLanguage === option.code
                      return (
                        <div
                          key={option.code}
                          role="button"
                          tabIndex={0}
                          onClick={() => {
                            handleLanguageChange(option.code.toLowerCase())
                          }}
                          onKeyDown={(e) => {
                            if (e.key === 'Enter' || e.key === ' ') {
                              handleLanguageChange(option.code.toLowerCase())
                            }
                          }}
                          dir={option.code === 'AR' ? 'rtl' : 'ltr'}
                          className={`flex min-h-11 items-center gap-2 px-4 py-3 transition-colors duration-150 focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main ${
                            active ? 'bg-[#FFF0F0] text-red-main' : 'text-[#1A1A1A] hover:bg-[#FFF0F0] hover:text-red-main'
                          }`}
                          style={{ cursor: 'pointer' }}
                        >
                          <img
                            src={option.flag}
                            alt={option.label}
                            style={{ width: 20, height: 14, objectFit: 'cover', borderRadius: 3 }}
                          />
                          <span className="flex-1 text-sm">{option.label}</span>
                          <span style={{ fontSize: 12, color: 'rgba(51,51,51,0.75)' }}>{option.code}</span>
                          {active && <CheckCircle size={14} className="text-red-main ml-2" />}
                        </div>
                      )
                    })}
                  </div>
                )}
              </div>

            {isAuthenticated ? (
              <div className="flex items-center gap-2">
                {currentUser.role !== 'CLIENT' && (
                  currentUser.picture ? (
                    <img
                      src={currentUser.picture}
                      alt=""
                      className="h-8 w-8 shrink-0 rounded-full border border-gray-border object-cover"
                    />
                  ) : (
                    <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-gray-bg text-gray-text">
                      <User size={16} aria-hidden="true" />
                    </span>
                  )
                )}
                <div className="hidden items-center gap-1.5 sm:flex">
                  <span className="max-w-[88px] truncate text-sm font-medium text-black-text">
                    {getUserDisplayName(currentUser)}
                  </span>
                  <RoleBadge role={currentUser.role} />
                </div>
                <span className="sm:hidden">
                  <RoleBadge role={currentUser.role} />
                </span>

                {(currentUser.role === 'ADMIN' || currentUser.role === 'VENDOR') &&
                  !location.pathname.startsWith('/admin') &&
                  !location.pathname.startsWith('/vendeur') && (
                    <Link
                      to={currentUser.role === 'ADMIN' ? '/admin/dashboard' : '/vendeur/dashboard'}
                      className={`inline-flex h-11 min-h-11 items-center justify-center rounded-md border px-3 text-sm font-medium transition-colors duration-200 ${
                        currentUser.role === 'ADMIN'
                          ? 'border-[#B30808] bg-[#B30808] text-white hover:bg-[#990606]'
                          : 'border-[#B30808] bg-white text-[#B30808] hover:bg-[#FFF0F0]'
                      }`}
                    >
                      {currentUser.role === 'ADMIN' ? 'Espace Admin' : 'Espace Vendeur'}
                    </Link>
                  )}
                {currentUser.role === 'CLIENT' && (
                  <Link
                    to="/mes-commandes"
                    className="inline-flex h-11 min-h-11 items-center justify-center rounded-md border border-red-main bg-white px-3 text-sm font-medium text-red-main transition-colors duration-200 hover:bg-red-light"
                  >
                    Mes commandes
                  </Link>
                )}

                <button
                  type="button"
                  onClick={logout}
                  className={`inline-flex h-11 min-h-11 items-center justify-center rounded-md px-2 text-sm font-medium transition-colors duration-200 ${
                    currentUser.role === 'ADMIN' ? 'bg-white text-[#B30808] border border-[#B30808] hover:bg-[#FFF0F0]' : 'bg-[#B30808] text-white hover:bg-[#990606]'
                  }`}
                  aria-label="Se déconnecter"
                  title="Se déconnecter"
                >
                  <LogOut size={16} className="sm:hidden" aria-hidden="true" />
                  <span className="hidden sm:inline">Se déconnecter</span>
                </button>
              </div>
            ) : (
              <div className="flex items-center gap-1 sm:gap-2">
                <Link
                  to="/connexion"
                    className="inline-flex h-10 min-h-10 w-10 shrink-0 items-center justify-center rounded-md border-[1.5px] border-red-main bg-white text-red-main transition-colors duration-200 hover:bg-red-main hover:text-white sm:h-11 sm:min-h-11 sm:w-auto sm:px-3 sm:gap-2"
                  aria-label="Se connecter"
                  title="Se connecter"
                >
                  <User size={18} aria-hidden="true" />
                  <span className="hidden sm:inline lg:hidden">Connexion</span>
                  <span className="hidden lg:inline">Se connecter</span>
                </Link>

              </div>
            )}

            <Link
              to="/vendeur/inscription"
              className="inline-flex h-11 min-h-11 shrink-0 items-center justify-center gap-2 rounded-md bg-red-main px-3 text-sm font-medium text-white transition-colors duration-200 hover:bg-red-dark focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main"
              aria-label="Vendre sur DiblaDi"
              title="Vendre sur DiblaDi"
            >
              <Store size={18} aria-hidden="true" />
              <span>Vendre sur DiblaDi</span>
            </Link>

            <Link
              to="/panier"
                  className="relative inline-flex h-11 min-h-11 w-11 shrink-0 items-center justify-center rounded-md text-black-text transition-colors duration-200 hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main"
              aria-label="Voir le panier"
            >
              <ShoppingCart size={20} aria-hidden="true" />
              {cartCount > 0 && (
                <span className="absolute right-0 top-0 inline-flex min-h-5 min-w-5 items-center justify-center rounded-full bg-red-main px-1 text-xs font-semibold text-white">
                  {cartCount}
                </span>
              )}
            </Link>
          </div>

          <div className="ml-auto flex shrink-0 items-center gap-0.5 sm:gap-1 lg:hidden">
            <button
              type="button"
              onClick={() => setMobileSearchOpen((open) => !open)}
              className="inline-flex h-10 w-10 items-center justify-center rounded-md text-black-text transition-colors hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main min-[380px]:hidden"
              aria-label="Rechercher"
              aria-expanded={mobileSearchOpen}
            >
              <Search size={20} aria-hidden="true" />
            </button>
            <Link
              to="/vendeur/inscription"
              className="inline-flex h-10 w-10 shrink-0 items-center justify-center gap-1 rounded-md bg-red-main text-white transition-colors hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main sm:h-11 sm:w-auto sm:min-w-11 sm:px-2 md:px-3"
              aria-label="Vendre sur DiblaDi"
              title="Vendre sur DiblaDi"
            >
              <Store size={20} aria-hidden="true" />
              <span className="hidden md:inline">Vendre</span>
            </Link>
            <Link
              to={isAuthenticated
                ? currentUser?.role === 'CLIENT' ? '/mes-commandes' : currentUser?.role === 'ADMIN' ? '/admin/dashboard' : '/vendeur/dashboard'
                : '/connexion'}
              className="inline-flex h-10 w-10 items-center justify-center rounded-md text-black-text transition-colors hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main sm:h-11 sm:w-11"
              aria-label={isAuthenticated ? 'Mon compte' : 'Se connecter'}
              title={isAuthenticated ? 'Mon compte' : 'Se connecter'}
            >
              {currentUser?.picture
                ? <img src={currentUser.picture} alt="" className="h-8 w-8 rounded-full object-cover" />
                : <User size={20} aria-hidden="true" />}
            </Link>
            <Link
              to="/panier"
              className="relative inline-flex h-10 w-10 items-center justify-center rounded-md text-black-text transition-colors hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main sm:h-11 sm:w-11"
              aria-label={`Voir le panier${cartCount > 0 ? `, ${cartCount} article${cartCount > 1 ? 's' : ''}` : ''}`}
            >
              <ShoppingCart size={20} aria-hidden="true" />
              {cartCount > 0 && <span className="absolute right-0 top-0 inline-flex min-h-5 min-w-5 items-center justify-center rounded-full bg-red-main px-1 text-xs font-semibold text-white">{cartCount}</span>}
            </Link>
            <button
              ref={mobileMenuButtonRef}
              type="button"
              onClick={() => setMobileMenuOpen((open) => !open)}
              className="inline-flex h-10 w-10 items-center justify-center rounded-md border border-gray-border text-black-text transition-colors hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main sm:h-11 sm:w-11"
              aria-label={mobileMenuOpen ? 'Fermer le menu' : 'Ouvrir le menu'}
              aria-expanded={mobileMenuOpen}
              aria-controls="mobile-marketplace-menu"
            >
              {mobileMenuOpen ? <X size={20} aria-hidden="true" /> : <Menu size={20} aria-hidden="true" />}
            </button>
          </div>
        </div>

          {mobileSearchOpen && (
            <div className="flex w-full items-center gap-2 border-t border-gray-border bg-white px-3 py-2 min-[380px]:hidden">
              <SearchBar
                query={searchQuery}
                onQueryChange={setSearchQuery}
                onSubmit={submitSearch}
                isSearching={isSearching}
                showResults={showResults}
                results={searchResults}
                containerRef={mobileSearchContainerRef}
                placeholder="Rechercher..."
                autoFocus
                onSelectResult={(path) => {
                  navigate(path)
                  setShowResults(false)
                  setMobileSearchOpen(false)
                }}
                className="flex-1"
              />
              <button
                type="button"
                onClick={() => { setMobileSearchOpen(false); setShowResults(false) }}
                className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-md text-gray-text transition-colors hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main"
                aria-label="Fermer la recherche"
              >
                <X size={20} aria-hidden="true" />
              </button>
            </div>
          )}

        <div
          className="absolute bottom-0 left-0 right-0 h-[2px] bg-gradient-to-r from-red-main via-orange-accent/80 to-orange-accent"
          aria-hidden="true"
        />
      </div>

      <div
        className="relative z-20 w-full border-t border-gray-border bg-white"
      >
        <nav ref={categoryNavRef} className="relative mx-auto w-full max-w-screen-xl overflow-visible px-3 sm:px-4" aria-label="Catégories">
          <div ref={categoryScrollRef} onScroll={() => setOpenCategoryId(null)} className="hide-scrollbar flex min-w-0 flex-nowrap items-center gap-1 overflow-x-auto overflow-y-visible py-1 lg:justify-center">
            {!categoriesLoading && activeCategories.map((category) => {
              const isOpen = openCategoryId === category.id
              const submenuId = `category-submenu-${category.id}`
              return (
                <button
                  key={category.id}
                  ref={(element) => { categoryButtonRefs.current[category.id] = element }}
                  type="button"
                  onClick={(event) => {
                    const opening = openCategoryId !== category.id
                    if (opening) {
                      const navRect = categoryNavRef.current.getBoundingClientRect()
                      const buttonRect = event.currentTarget.getBoundingClientRect()
                      const submenuWidth = categorySubmenuRef.current?.getBoundingClientRect().width || 256
                      const maxLeft = Math.max(0, categoryNavRef.current.clientWidth - submenuWidth)
                      setSubmenuLeft(Math.max(0, Math.min(buttonRect.left - navRect.left, maxLeft)))
                    }
                    setOpenCategoryId(opening ? category.id : null)
                  }}
                  className={`inline-flex min-h-11 shrink-0 items-center gap-1 whitespace-nowrap rounded-md px-3 py-2 text-sm font-semibold transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main xl:px-4 xl:text-[15px] ${activeCategory === category.name || location.pathname === `/categorie-parent/${category.slug}` ? 'bg-red-light text-red-main' : 'text-gray-900 hover:bg-red-light hover:text-red-main'}`}
                  aria-expanded={isOpen}
                  aria-controls={submenuId}
                  aria-haspopup="true"
                >
                  {category.name}
                  <ChevronDown size={14} className={`shrink-0 transition-transform ${isOpen ? 'rotate-180' : ''}`} aria-hidden="true" />
                </button>
              )
            })}
          </div>
          <div className="pointer-events-none absolute inset-y-0 right-0 w-8 bg-gradient-to-l from-white to-transparent sm:w-10 lg:hidden" aria-hidden="true" />
          {openCategoryId != null && (() => {
            const category = activeCategories.find((item) => item.id === openCategoryId)
            if (!category) return null
            const submenuId = `category-submenu-${category.id}`
            return (
              <div ref={categorySubmenuRef} id={submenuId} style={{ '--submenu-left': `${submenuLeft}px` }} className="absolute left-0 right-0 top-full z-50 max-h-[min(70vh,28rem)] overflow-y-auto rounded-b-lg border-t-[3px] border-red-main bg-white py-2 shadow-[0_12px_30px_rgba(0,0,0,0.2)] sm:left-4 sm:right-4 lg:left-[var(--submenu-left)] lg:right-auto lg:min-w-64 lg:max-w-[min(24rem,calc(100vw-2rem))]">
                <Link to={`/categorie-parent/${category.slug}`} onClick={() => setOpenCategoryId(null)} className="flex min-h-11 items-center px-5 py-3 text-sm font-semibold text-red-main hover:bg-red-light focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">Toutes les catégories</Link>
                {category.subcategories.map((subcategory) => (
                  <Link key={subcategory.id} to={`/categorie/${subcategory.slug}`} onClick={() => setOpenCategoryId(null)} className="flex min-h-11 items-center px-5 py-3 text-sm text-gray-text hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">{subcategory.name}</Link>
                ))}
                {!category.subcategories.length && <p className="px-5 py-3 text-sm text-gray-text">Aucune sous-catégorie disponible.</p>}
              </div>
            )
          })()}
        </nav>
      </div>

      <AnimatePresence>
        {mobileMenuOpen && (
          <motion.div className="fixed inset-0 z-[60] lg:hidden" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}>
            <button type="button" className="absolute inset-0 bg-black/40" onClick={() => setMobileMenuOpen(false)} aria-label="Fermer le menu" />
            <motion.aside
              ref={mobileMenuRef}
              id="mobile-marketplace-menu"
              role="dialog"
              aria-modal="true"
              aria-label="Menu principal"
              className="absolute inset-y-0 left-0 flex w-[min(86vw,22rem)] max-w-full flex-col overflow-y-auto bg-white p-4 shadow-xl sm:p-5"
              initial={{ x: '-100%' }}
              animate={{ x: 0 }}
              exit={{ x: '-100%' }}
            >
              <div className="mb-4 flex items-center justify-between gap-3">
                <BrandLogo className="min-w-0" textClassName="brand-logo text-xl text-red-main" />
                <button type="button" onClick={() => setMobileMenuOpen(false)} className="inline-flex h-11 w-11 shrink-0 items-center justify-center rounded-md text-gray-text hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main" aria-label="Fermer le menu">
                  <X size={20} aria-hidden="true" />
                </button>
              </div>

              <div className="mb-4 border-b border-gray-border pb-4">
                <p className="mb-2 text-xs font-bold uppercase tracking-wide text-gray-text">Langue</p>
                <div className="grid grid-cols-3 gap-2">
                  {languageOptions.map((option) => (
                    <button key={option.code} type="button" onClick={() => handleLanguageChange(option.code.toLowerCase())} className={`inline-flex min-h-11 min-w-0 items-center justify-center gap-1 rounded-md border px-2 text-xs focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-red-main ${selectedLanguage === option.code ? 'border-red-main bg-red-light text-red-main' : 'border-gray-border text-gray-text hover:bg-gray-bg'}`} aria-pressed={selectedLanguage === option.code}>
                      <img src={option.flag} alt="" className="h-3.5 w-5 shrink-0 rounded-sm object-cover" />
                      <span className="truncate">{option.code}</span>
                    </button>
                  ))}
                </div>
              </div>

              <nav className="space-y-1" aria-label="Aide et informations">
                <p className="mb-2 px-3 text-xs font-bold uppercase tracking-wide text-gray-text">Aide et informations</p>
                <Link to="/#faq" onClick={() => setMobileMenuOpen(false)} className="flex min-h-11 items-center rounded-md px-3 text-sm text-gray-text hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">Aide et FAQ</Link>
                <Link to="/cgu" onClick={() => setMobileMenuOpen(false)} className="flex min-h-11 items-center rounded-md px-3 text-sm text-gray-text hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">Conditions générales d’utilisation</Link>
                <Link to="/confidentialite" onClick={() => setMobileMenuOpen(false)} className="flex min-h-11 items-center rounded-md px-3 text-sm text-gray-text hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">Politique de confidentialité</Link>
                <Link to="/mentions-legales" onClick={() => setMobileMenuOpen(false)} className="flex min-h-11 items-center rounded-md px-3 text-sm text-gray-text hover:bg-red-light hover:text-red-main focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-main">Mentions légales</Link>
              </nav>
            </motion.aside>
          </motion.div>
        )}
      </AnimatePresence>
    </header>
  )
}

export default Header
