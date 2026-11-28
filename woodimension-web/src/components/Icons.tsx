/** Line icons drawn to sit together in the navigation (24×24, stroke uses the text colour). */
export type IconName = 'home' | 'shop' | 'studio' | 'collection' | 'orders' | 'labs' | 'settings'

const PATHS: Record<IconName, string[]> = {
  home: ['M3.5 10.2 12 3.5l8.5 6.7V19a1.5 1.5 0 0 1-1.5 1.5h-4.2v-5.8H9.2v5.8H5A1.5 1.5 0 0 1 3.5 19z'],
  shop: ['M5.2 8h13.6l-1.1 11.1a1.5 1.5 0 0 1-1.5 1.4H7.8a1.5 1.5 0 0 1-1.5-1.4z', 'M9 10.5V7a3 3 0 0 1 6 0v3.5'],
  studio: [
    'M12 3.5a8.5 8.5 0 1 0 0 17c1.2 0 1.8-.9 1.3-1.9-.6-1.2.2-2.6 1.6-2.6h2.1a3.5 3.5 0 0 0 3.5-3.5c0-5-3.8-9-8.5-9z',
    'M7.6 12.2h.01M9.6 8h.01M14.4 8h.01',
  ],
  collection: ['M4 7.5V19a1.5 1.5 0 0 0 1.5 1.5H16', 'M8 3.5h10.5A1.5 1.5 0 0 1 20 5v11a1.5 1.5 0 0 1-1.5 1.5H9.5A1.5 1.5 0 0 1 8 16z', 'M13 3.5v6l2-1.5 2 1.5v-6'],
  orders: ['M3.5 7.5 12 3.2l8.5 4.3v9L12 20.8l-8.5-4.3z', 'M3.8 7.7 12 12l8.2-4.3', 'M12 12v8.6'],
  labs: ['M9 3.5h6', 'M10 3.5v5.7l-5.3 9.2A1.5 1.5 0 0 0 6 20.5h12a1.5 1.5 0 0 0 1.3-2.1L14 9.2V3.5', 'M7.4 15h9.2'],
  settings: [
    'M12 15.2a3.2 3.2 0 1 0 0-6.4 3.2 3.2 0 0 0 0 6.4z',
    'M19.1 14.6a1.5 1.5 0 0 0 .3 1.6l.1.1a1.8 1.8 0 1 1-2.6 2.6l-.1-.1a1.5 1.5 0 0 0-1.6-.3 1.5 1.5 0 0 0-.9 1.4v.2a1.8 1.8 0 1 1-3.6 0v-.1a1.5 1.5 0 0 0-1-1.4 1.5 1.5 0 0 0-1.6.3l-.1.1a1.8 1.8 0 1 1-2.6-2.6l.1-.1a1.5 1.5 0 0 0 .3-1.6 1.5 1.5 0 0 0-1.4-.9h-.2a1.8 1.8 0 1 1 0-3.6h.1a1.5 1.5 0 0 0 1.4-1 1.5 1.5 0 0 0-.3-1.6l-.1-.1a1.8 1.8 0 1 1 2.6-2.6l.1.1a1.5 1.5 0 0 0 1.6.3h.1a1.5 1.5 0 0 0 .9-1.4v-.2a1.8 1.8 0 1 1 3.6 0v.1a1.5 1.5 0 0 0 .9 1.4 1.5 1.5 0 0 0 1.6-.3l.1-.1a1.8 1.8 0 1 1 2.6 2.6l-.1.1a1.5 1.5 0 0 0-.3 1.6v.1a1.5 1.5 0 0 0 1.4.9h.2a1.8 1.8 0 1 1 0 3.6h-.1a1.5 1.5 0 0 0-1.4.9z',
  ],
}

export function Icon({ name, className = 'icon' }: { name: IconName; className?: string }) {
  return (
    <svg className={className} viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false">
      {PATHS[name].map((d) => <path key={d} d={d} />)}
    </svg>
  )
}
