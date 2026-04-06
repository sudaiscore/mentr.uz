'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { listParentChildren, type ParentChild } from '@/lib/api/parents';

function formatDate(value?: string) {
  if (!value) return '—';
  return new Date(value).toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

export default function ParentChildrenPage() {
  const [children, setChildren] = useState<ParentChild[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;

    async function loadChildren() {
      setLoading(true);
      setError('');

      try {
        const result = await listParentChildren();
        if (!cancelled) {
          setChildren(
            [...result].sort((a, b) => a.fullName.localeCompare(b.fullName)),
          );
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : 'Could not load your children right now.',
          );
          setChildren([]);
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadChildren();

    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold text-gray-900">Children</h2>
        <p className="mt-1 text-sm text-gray-500">
          All students linked to your parent account.
        </p>
      </div>

      {error ? (
        <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      {loading ? (
        <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center text-sm text-gray-400 shadow-sm">
          Loading children…
        </div>
      ) : children.length === 0 ? (
        <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center shadow-sm">
          <p className="text-3xl">🧒</p>
          <h3 className="mt-3 text-lg font-semibold text-gray-900">No children linked</h3>
          <p className="mt-2 text-sm text-gray-500">
            Ask your teacher or administrator to connect your parent profile to a student.
          </p>
        </div>
      ) : (
        <div className="grid gap-4 lg:grid-cols-2">
          {children.map((child) => (
            <article
              key={child.id}
              className="rounded-3xl border border-gray-100 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-emerald-600">
                    Student
                  </p>
                  <h3 className="mt-1 text-xl font-semibold text-gray-900">{child.fullName}</h3>
                  <p className="mt-1 text-sm text-gray-500">{child.phone || 'No phone number'}</p>
                </div>
                <Link
                  href={`/parent/children/${child.id}`}
                  className="rounded-xl bg-gray-900 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-gray-800"
                >
                  Open profile
                </Link>
              </div>

              <div className="mt-5 grid gap-3 sm:grid-cols-3">
                <div className="rounded-2xl bg-gray-50 p-4">
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                    Status
                  </p>
                  <p className="mt-3 text-base font-semibold text-gray-900">
                    {child.status ?? '—'}
                  </p>
                </div>
                <div className="rounded-2xl bg-gray-50 p-4">
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                    Account
                  </p>
                  <p className="mt-3 text-base font-semibold text-gray-900">
                    {child.hasUserAccount ? 'Linked' : 'Profile only'}
                  </p>
                </div>
                <div className="rounded-2xl bg-gray-50 p-4">
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                    Added
                  </p>
                  <p className="mt-3 text-base font-semibold text-gray-900">
                    {formatDate(child.createdAt)}
                  </p>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
