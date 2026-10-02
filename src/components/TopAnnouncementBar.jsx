import { Percent, Tag, Truck, Wallet } from 'lucide-react'

const announcements = [
  { icon: Truck, text: 'Livraison rapide partout au Maroc' },
  { icon: Wallet, text: 'Paiement à la livraison disponible' },
  { icon: Tag, text: 'Soldes et offres exclusives chaque semaine' },
  { icon: Percent, text: 'Jusqu\'à -30% sur une sélection de produits' },
]

const duplicatedAnnouncements = [...announcements, ...announcements]

function TopAnnouncementBar() {
  return (
    <div
      className="relative z-40 w-full overflow-hidden bg-gradient-to-r from-red-main to-orange-accent"
      role="region"
      aria-label="Annonces promotionnelles"
    >
      <div className="announcement-marquee w-full overflow-hidden">
        <div className="announcement-track flex items-center py-2 text-xs leading-normal sm:py-2.5 sm:text-sm">
          {duplicatedAnnouncements.map((item, index) => {
            const Icon = item.icon

            return (
              <div key={`${item.text}-${index}`} className="flex items-center">
                <span className="inline-flex items-center gap-1.5 whitespace-nowrap px-6 font-medium text-white sm:px-8">
                  <Icon size={14} aria-hidden="true" />
                  {item.text}
                </span>
                <span className="text-white/50" aria-hidden="true">
                  •
                </span>
              </div>
            )
          })}
        </div>
      </div>
    </div>
  )
}

export default TopAnnouncementBar
