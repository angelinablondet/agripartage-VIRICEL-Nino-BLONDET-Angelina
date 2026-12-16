import type { Metadata } from 'next'
import { Navigation } from '@/components/Navigation'
import './globals.css'

export const metadata: Metadata = {
  title: 'AgriPartage — CUMA du Haut-Limousin',
  description: 'Gestion du matériel partagé de la CUMA',
}

export default function RootLayout({ children }: LayoutProps<'/'>) {
  return (
    <html lang="fr">
      <body className="min-h-screen bg-stone-50 text-gray-900">
        <Navigation />
        <main className="mx-auto flex max-w-5xl flex-col gap-6 p-6">{children}</main>
      </body>
    </html>
  )
}
