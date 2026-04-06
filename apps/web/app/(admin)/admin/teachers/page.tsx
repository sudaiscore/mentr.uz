'use client';

import Link from 'next/link';
import { FormEvent, useEffect, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import {
  createAdminTeacher,
  listAdminTeachers,
  type AdminTeacherListItem,
} from '@/lib/api/admin';

function formatWhen(value: string) {
  return new Date(value).toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

export default function AdminTeachersPage() {
  const [teachers, setTeachers] = useState<AdminTeacherListItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [submittedSearch, setSubmittedSearch] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState('');
  const [fullName, setFullName] = useState('');
  const [brandName, setBrandName] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('changeme1');

  async function loadTeachers(activeSearch = submittedSearch) {
    setLoading(true);
    setError('');
    try {
      const response = await listAdminTeachers({ search: activeSearch || undefined, page: 0, size: 50 });
      setTeachers(response.content);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load teachers.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadTeachers(submittedSearch);
  }, [submittedSearch]);

  async function handleCreate(e: FormEvent) {
    e.preventDefault();
    setCreateError('');
    if (!fullName.trim() || !phone.trim() || !password.trim()) {
      setCreateError('Full name, phone, and password are required.');
      return;
    }

    setCreating(true);
    try {
      await createAdminTeacher({
        fullName: fullName.trim(),
        brandName: brandName.trim() || undefined,
        phone: phone.trim(),
        password: password.trim(),
      });
      setFullName('');
      setBrandName('');
      setPhone('');
      setPassword('changeme1');
      setShowCreate(false);
      await loadTeachers(submittedSearch);
    } catch (err) {
      setCreateError(err instanceof ApiError ? err.message : 'Failed to create teacher.');
    } finally {
      setCreating(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Teachers</h1>
          <p className="text-sm text-gray-500">Search, inspect, and manage teacher account status.</p>
        </div>
        <button onClick={() => setShowCreate((value) => !value)} className="btn-primary text-sm">
          {showCreate ? 'Close form' : 'Create teacher'}
        </button>
      </div>

      {showCreate && (
        <form onSubmit={handleCreate} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <div className="mb-4">
            <h2 className="text-lg font-semibold text-gray-900">Create teacher account</h2>
            <p className="text-sm text-gray-500">Creates a login-enabled teacher tenant with active access.</p>
          </div>

          {createError && (
            <div className="mb-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{createError}</div>
          )}

          <div className="grid gap-4 md:grid-cols-2">
            <label className="block text-sm text-gray-600">
              Full name
              <input value={fullName} onChange={(e) => setFullName(e.target.value)} className="input-base mt-1 w-full" />
            </label>
            <label className="block text-sm text-gray-600">
              Brand name
              <input value={brandName} onChange={(e) => setBrandName(e.target.value)} className="input-base mt-1 w-full" />
            </label>
            <label className="block text-sm text-gray-600">
              Phone
              <input value={phone} onChange={(e) => setPhone(e.target.value)} className="input-base mt-1 w-full" placeholder="+998901234570" />
            </label>
            <label className="block text-sm text-gray-600">
              Password
              <input value={password} onChange={(e) => setPassword(e.target.value)} className="input-base mt-1 w-full" type="text" />
            </label>
          </div>

          <div className="mt-4 flex justify-end">
            <button type="submit" disabled={creating} className="btn-primary text-sm disabled:opacity-60">
              {creating ? 'Creating…' : 'Create teacher'}
            </button>
          </div>
        </form>
      )}

      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            setSubmittedSearch(search.trim());
          }}
          className="mb-4 flex flex-wrap gap-2"
        >
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="input-base min-w-64 flex-1"
            placeholder="Search by teacher name, brand, or phone"
          />
          <button type="submit" className="btn-outline text-sm px-4 py-2">Search</button>
          {(search || submittedSearch) && (
            <button
              type="button"
              onClick={() => {
                setSearch('');
                setSubmittedSearch('');
              }}
              className="text-sm text-gray-400 transition-colors hover:text-gray-700"
            >
              Clear
            </button>
          )}
        </form>

        {error && (
          <div className="mb-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>
        )}

        {loading ? (
          <div className="py-12 text-center text-sm text-gray-400">Loading teachers…</div>
        ) : teachers.length === 0 ? (
          <div className="rounded-xl border border-dashed border-gray-200 bg-gray-50 px-4 py-10 text-center text-sm text-gray-400">
            No teachers found.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="border-b border-gray-100 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
                <tr>
                  <th className="px-3 py-3">Teacher</th>
                  <th className="px-3 py-3">Phone</th>
                  <th className="px-3 py-3">Status</th>
                  <th className="px-3 py-3 text-right">Students</th>
                  <th className="px-3 py-3 text-right">Groups</th>
                  <th className="px-3 py-3">Created</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {teachers.map((teacher) => (
                  <tr key={teacher.id} className="hover:bg-gray-50">
                    <td className="px-3 py-3">
                      <Link href={`/admin/teachers/${teacher.id}`} className="block">
                        <p className="font-medium text-gray-900">{teacher.fullName}</p>
                        <p className="text-xs text-gray-400">{teacher.brandName ?? 'No brand name set'}</p>
                      </Link>
                    </td>
                    <td className="px-3 py-3 text-gray-600">{teacher.phone}</td>
                    <td className="px-3 py-3">
                      <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${
                        teacher.active ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'
                      }`}>
                        {teacher.status}
                      </span>
                    </td>
                    <td className="px-3 py-3 text-right font-medium text-gray-900">{teacher.studentsCount}</td>
                    <td className="px-3 py-3 text-right font-medium text-gray-900">{teacher.groupsCount}</td>
                    <td className="px-3 py-3 text-gray-500">{formatWhen(teacher.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
