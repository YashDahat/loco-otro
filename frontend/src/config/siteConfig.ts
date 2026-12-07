// Loco Otro site configuration (shell header + footer).
import type { SiteConfig } from '@/shell';

export const siteConfig: SiteConfig = {
  header: {
    brandName: 'Loco Otro',
    logoUrl: null,
    navLinks: [
      { label: 'Menu', href: '/menu' },
      { label: 'Brunch', href: '/brunch' },
      { label: 'Pickup', href: '/lunch' },
      { label: 'Visit', href: '/visit' },
      { label: 'Our story', href: '/story' },
      { label: 'Support', href: '/support' },
    ],
    ctaButton: { label: 'Book a table', href: '/book' },
    showAuth: true,
  },
  footer: {
    brandName: 'Loco Otro · लोको ओत्रो',
    tagline: 'Small plates, two moods, one table. Open 8 am to midnight in Aundh. Questions? Write to us on Support: the team replies on your case thread, usually the same day.',
    address: 'Aquila, next to Kirloskar House, Anand Park, Aundh, Pune 411067 (1st & 2nd floor, valet at the entrance)',
    phone: '+918956575607',
    email: null,
    openingHours: 'Mon, Wed to Sun 8 am to 12 am · Tuesday 12 pm to 12 am',
    quickLinks: [
      { label: 'Book a table', href: '/book' },
      { label: 'Sunday Brunch', href: '/brunch' },
      { label: 'Order for pickup', href: '/menu' },
      { label: 'My account', href: '/account/hub' },
      { label: 'My orders', href: '/orders' },
      { label: 'Support', href: '/support' },
      { label: 'Suggest an idea', href: '/suggest' },
      { label: 'WhatsApp us', href: 'https://wa.me/918956575607', external: true },
      { label: 'Get directions', href: 'https://www.google.com/maps/place/?q=place_id:ChIJMxgKMCK_wjsRvUtgTVG0c6c', external: true },
      { label: 'Loyalty terms', href: '/loyalty-terms' },
    ],
    socialLinks: [{ platform: 'whatsapp', url: 'https://wa.me/918956575607' }],
  },
};

export default siteConfig;
