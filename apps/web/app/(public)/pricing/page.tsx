export default function PricingPage() {
  return (
    <section className="container-page py-20 text-center">
      <h1 className="mb-3 text-4xl font-bold text-gray-900">Simple, transparent pricing</h1>
      <p className="mb-12 text-gray-500">One plan. No hidden fees.</p>
      <div className="mx-auto max-w-sm rounded-2xl border border-indigo-100 bg-indigo-50 p-8 shadow-sm">
        <p className="mb-1 text-sm font-semibold uppercase tracking-wide text-indigo-600">Pro</p>
        <p className="mb-4 text-4xl font-bold text-gray-900">
          $9<span className="text-base font-normal text-gray-500">/mo</span>
        </p>
        <ul className="mb-6 space-y-2 text-left text-sm text-gray-600">
          <li>✔ Unlimited students & groups</li>
          <li>✔ Full lesson scheduling</li>
          <li>✔ Attendance, payments, homework</li>
          <li>✔ Analytics dashboard</li>
          <li>✔ Telegram notifications</li>
        </ul>
        <a href="/signup" className="btn-primary w-full justify-center">
          Start free trial
        </a>
      </div>
      <p className="mt-6 text-xs text-gray-400">🚧 Pricing is a placeholder — not yet implemented</p>
    </section>
  );
}
