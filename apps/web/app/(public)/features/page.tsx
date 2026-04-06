export default function FeaturesPage() {
  const features = [
    { icon: '👥', title: 'Student Management', desc: 'Track students, parents, and contact info in one place.' },
    { icon: '📅', title: 'Lesson Scheduling', desc: 'Schedule recurring and one-time lessons by group.' },
    { icon: '✅', title: 'Attendance Tracking', desc: 'Take attendance per lesson in seconds.' },
    { icon: '💳', title: 'Payment Tracking', desc: 'Record monthly payments and outstanding balances.' },
    { icon: '📝', title: 'Homework & Tests', desc: 'Assign homework and record test scores.' },
    { icon: '📊', title: 'Analytics', desc: 'Visualize student progress and revenue over time.' },
  ];

  return (
    <section className="container-page py-20">
      <div className="mb-12 text-center">
        <h1 className="mb-3 text-4xl font-bold text-gray-900">Everything you need to teach better</h1>
        <p className="text-gray-500">mentr.uz gives tutors a single workspace for their entire business.</p>
      </div>
      <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
        {features.map((f) => (
          <div key={f.title} className="rounded-xl border border-gray-100 p-6 shadow-sm">
            <div className="mb-3 text-3xl">{f.icon}</div>
            <h2 className="mb-1 font-semibold text-gray-900">{f.title}</h2>
            <p className="text-sm text-gray-500">{f.desc}</p>
          </div>
        ))}
      </div>
    </section>
  );
}
