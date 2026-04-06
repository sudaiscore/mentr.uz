export default function HomePage() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center bg-white">
      <div className="container-page text-center">
        <div className="mx-auto mb-6 flex h-16 w-16 items-center justify-center rounded-2xl bg-indigo-600 text-white text-2xl font-bold shadow-lg">
          M
        </div>
        <h1 className="mb-4 text-5xl font-bold tracking-tight text-gray-900">
          mentr<span className="text-indigo-600">.uz</span>
        </h1>
        <p className="mx-auto mb-8 max-w-xl text-lg text-gray-500">
          The all-in-one CRM platform for individual tutors. Manage students, groups, payments,
          and more — all in one place.
        </p>
        <div className="flex items-center justify-center gap-4">
          <a href="/login" className="btn-primary">
            Get started
          </a>
          <a href="/features" className="btn-outline">
            See features
          </a>
        </div>
        <p className="mt-12 text-xs text-gray-400">
          🚧 Platform under construction — foundation scaffold only
        </p>
      </div>
    </main>
  );
}
