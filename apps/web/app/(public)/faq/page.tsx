const faqs = [
  { q: 'What is mentr.uz?', a: 'mentr.uz is a CRM platform designed specifically for individual tutors — to manage students, groups, schedules, payments, and more.' },
  { q: 'Who is this for?', a: 'Individual tutors and small tutoring centers who want to stop using spreadsheets and WhatsApp to run their business.' },
  { q: 'Do parents and students get access?', a: 'Yes. Parents can log in to a parent portal to view their child\'s progress, attendance, and payments. Students get their own dashboard.' },
  { q: 'Is it free?', a: 'We offer a free trial period. After that, a simple monthly subscription applies. See Pricing for details.' },
  { q: 'What language is supported?', a: 'The platform will support Uzbek, Russian, and English.' },
];

export default function FaqPage() {
  return (
    <section className="container-page py-20">
      <div className="mx-auto max-w-2xl">
        <div className="mb-10 text-center">
          <h1 className="mb-2 text-4xl font-bold text-gray-900">Frequently asked questions</h1>
          <p className="text-gray-500">Can&apos;t find your answer? Contact us.</p>
        </div>
        <div className="space-y-4">
          {faqs.map((item) => (
            <details key={item.q} className="rounded-xl border border-gray-100 p-5 shadow-sm">
              <summary className="cursor-pointer font-semibold text-gray-900">{item.q}</summary>
              <p className="mt-3 text-sm text-gray-600">{item.a}</p>
            </details>
          ))}
        </div>
      </div>
    </section>
  );
}
