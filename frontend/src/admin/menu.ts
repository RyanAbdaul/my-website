/** The admin panel's pages, in the tabs of its header. The side bar shows the pages of one tab; the first page is where the tab opens. */
export type AdminPage = { to: string; label: string; icon: string }
export type AdminTab = { name: string; pages: AdminPage[] }

export const OVERVIEW: AdminPage = { to: '/admin', label: 'Overview', icon: 'M3 12l9-8 9 8M5 10v10h14V10' }

export const TABS: AdminTab[] = [
  {
    name: 'Overview',
    pages: [
      OVERVIEW,
      { to: '/admin/add', label: 'Add something', icon: 'M12 5v14M5 12h14' },
    ],
  },
  {
    name: 'Money',
    pages: [
      { to: '/admin/payments', label: 'Payments', icon: 'M3 7h18v10H3zM3 11h18M7 15h3' },
      { to: '/admin/requests', label: 'Clients', icon: 'M4 5h16v11H9l-5 4zM8 9h8M8 12h5' },
      { to: '/admin/service-prices', label: 'Services', icon: 'M4 4h8l8 8-8 8-8-8zM8 8v.01' },
    ],
  },
  {
    name: 'Students',
    pages: [
      { to: '/admin/submissions', label: 'Review code', icon: 'M9 5h6M9 3h6v4H9zM6 5H5v16h14V5h-1M9 13l2 2 4-4' },
      { to: '/admin/projects-to-review', label: 'Review projects', icon: 'M5 4l9 9M14 13l2-2M12 15l2-2M14 14l5 5M19 4l-9 9M8 11l2 2M6 13l2 2M10 14l-5 5' },
      { to: '/admin/students', label: 'Students', icon: 'M16 19v-1a4 4 0 0 0-8 0v1M12 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6M20 19v-1a3 3 0 0 0-2-2.8M16 5.2a3 3 0 0 1 0 5.6' },
      { to: '/admin/access-codes', label: 'Access codes', icon: 'M15 7a4 4 0 1 1-3.9 5H8v3H5v-3H3V10h8.1A4 4 0 0 1 15 7z' },
      { to: '/admin/events', label: 'Events', icon: 'M4 6h16v14H4zM4 10h16M8 3v4M16 3v4M9 15l2 2 4-4' },
    ],
  },
  {
    name: 'Content',
    pages: [
      { to: '/admin/courses', label: 'Courses', icon: 'M4 5h16v11H4zM8 20h8M12 16v4M10 8.5v4l3.5-2z' },
      { to: '/admin/paths', label: 'Paths & packages', icon: 'M6 20a2 2 0 1 0 0-4 2 2 0 0 0 0 4M18 8a2 2 0 1 0 0-4 2 2 0 0 0 0 4M8 18h7a3.5 3.5 0 0 0 0-7H9a3.5 3.5 0 0 1 0-7h7' },
      { to: '/admin/articles', label: 'Articles', icon: 'M5 4h10l4 4v12H5zM14 4v5h5M8 13h8M8 17h6' },
      { to: '/admin/feeds', label: 'Feeds', icon: 'M7 3h10v18H7zM11 9.5v5l4-2.5z' },
      { to: '/admin/translations', label: 'Translations', icon: 'M4 6h9M8.5 4v2M11 6c-1 4-4 7-7 8M6 9c1 2 3 4 5 5M12 20l4-9 4 9M13.5 17h5' },
    ],
  },
  {
    name: 'Website',
    pages: [
      { to: '/admin/home-page', label: 'Home page art', icon: 'M4 5h16v14H4zM8 15l3-3 3 3 2-2 4 4M9 9.5a1 1 0 1 0 0-.01' },
      { to: '/admin/pins', label: 'Pinned on the site', icon: 'M4 9v6h3l8 4V5L7 9zM18 9a4 4 0 0 1 0 6' },
      { to: '/admin/site-status', label: 'Open or closed', icon: 'M5 21V4h14v17M3 21h18M14.5 12v.01' },
      { to: '/admin/claude', label: 'Claude', icon: 'M12 3v6M12 15v6M3 12h6M15 12h6M6 6l3.5 3.5M14.5 14.5L18 18M18 6l-3.5 3.5M9.5 14.5L6 18' },
      { to: '/admin/activity', label: 'Log', icon: 'M12 7v5l3 2M4 12a8 8 0 1 0 2.5-5.8M4 4v4h4' },
      { to: '/admin/trash', label: 'Trash', icon: 'M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13' },
    ],
  },
  {
    name: 'About you',
    pages: [
      { to: '/admin/profile', label: 'Profile & LinkedIn', icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8M4 21a8 8 0 0 1 16 0' },
      { to: '/admin/portfolio', label: 'Portfolio', icon: 'M4 8h16v11H4zM9 8V5h6v3' },
      { to: '/admin/social', label: 'Social links', icon: 'M10 14l4-4M8.5 11.5l-2 2a3 3 0 0 0 4 4l2-2M15.5 12.5l2-2a3 3 0 0 0-4-4l-2 2' },
    ],
  },
]

/** Whether an address is this page, or something opened inside it, such as one payment. */
export const isOn = (page: AdminPage, path: string) => path.replace(/\/$/, '') === page.to || (page !== OVERVIEW && path.startsWith(`${page.to}/`))

/** The tab an address belongs to. */
export const tabOf = (path: string) => TABS.find((tab) => tab.pages.some((page) => isOn(page, path))) ?? TABS[0]!
