import Link from 'next/link';

export default function PublicLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-screen flex-col">
      {/* Public navigation */}
      <header className="border-b border-gray-100 bg-white">
        <nav className="container-page flex h-16 items-center justify-between">
          <Link href="/" className="flex items-center gap-2">
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-600 text-sm font-bold text-white">
              M
            </span>
            <span className="font-semibold text-gray-900">
              mentr<span className="text-indigo-600">.uz</span>
            </span>
          </Link>

          <ul className="hidden items-center gap-6 text-sm font-medium text-gray-600 md:flex">
            <li>
              <Link href="/features" className="hover:text-gray-900 transition-colors">
                Features
              </Link>
            </li>
            <li>
              <Link href="/pricing" className="hover:text-gray-900 transition-colors">
                Pricing
              </Link>
            </li>
            <li>
              <Link href="/faq" className="hover:text-gray-900 transition-colors">
                FAQ
              </Link>
            </li>
          </ul>

          <div className="flex items-center gap-3">
            <Link href="/login" className="btn-outline text-sm px-4 py-2">
              Sign in
            </Link>
            <Link href="/signup" className="btn-primary text-sm px-4 py-2">
              Get started
            </Link>
          </div>
        </nav>
      </header>

      <main className="flex-1">{children}</main>

      <footer className="border-t border-gray-100 py-8 text-center text-sm text-gray-400">
        © {new Date().getFullYear()} mentr.uz · All rights reserved
      </footer>
    </div>
  );
}
