export default function SettingsLanguagePage() {
  return (
    <div>
      <h1 className="mb-1 text-2xl font-bold text-gray-900">Language</h1>
      <p className="mb-6 text-sm text-gray-500">Choose your preferred display language.</p>
      <div className="flex gap-3">
        {(['🇺🇿 O\'zbekcha', '🇷🇺 Русский', '🇬🇧 English'] as const).map((lang) => (
          <button
            key={lang}
            className="rounded-xl border border-gray-200 px-5 py-3 text-sm font-medium text-gray-700 hover:border-indigo-400 hover:text-indigo-600 transition-colors"
          >
            {lang}
          </button>
        ))}
      </div>
      <p className="mt-4 text-xs text-gray-400">🚧 Language switching — not yet implemented</p>
    </div>
  );
}
