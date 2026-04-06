'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import {
  listStudents,
  createStudent,
  type StudentListItem,
  type StudentStatus,
} from '@/lib/api/students';
import { ApiError } from '@/lib/api/client';

const STATUS_BADGE: Record<StudentStatus, string> = {
  ACTIVE:   'bg-green-50 text-green-700',
  INACTIVE: 'bg-gray-100 text-gray-500',
};

// ─── Create Modal ─────────────────────────────────────────────────────────────

function CreateStudentModal({
  onClose,
  onCreated,
}: {
  onClose: () => void;
  onCreated: (s: StudentListItem) => void;
}) {
  const [firstName, setFirstName] = useState('');
  const [lastName,  setLastName]  = useState('');
  const [phone,     setPhone]     = useState('');
  const [notes,     setNotes]     = useState('');
  const [error,     setError]     = useState('');
  const [saving,    setSaving]    = useState(false);
  const firstRef = useRef<HTMLInputElement>(null);

  useEffect(() => { firstRef.current?.focus(); }, []);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    if (!firstName.trim()) { setError('First name is required.'); return; }
    if (!lastName.trim())  { setError('Last name is required.');  return; }
    setSaving(true);
    try {
      const student = await createStudent({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        phone: phone.trim() || undefined,
        notes: notes.trim() || undefined,
      });
      onCreated(student);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not create student.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
      <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
        <h2 className="mb-4 text-lg font-semibold text-gray-900">Add student</h2>
        {error && (
          <div className="mb-3 rounded-lg bg-red-50 border border-red-200 px-4 py-2 text-sm text-red-700">{error}</div>
        )}
        <form onSubmit={handleSubmit} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">First name *</label>
              <input ref={firstRef} value={firstName} onChange={(e) => setFirstName(e.target.value)}
                className="input-base w-full" placeholder="Amir" disabled={saving} />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Last name *</label>
              <input value={lastName} onChange={(e) => setLastName(e.target.value)}
                className="input-base w-full" placeholder="Karimov" disabled={saving} />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Phone</label>
            <input type="tel" value={phone} onChange={(e) => setPhone(e.target.value)}
              className="input-base w-full" placeholder="+998 90 123 45 67" disabled={saving} />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Notes</label>
            <textarea value={notes} onChange={(e) => setNotes(e.target.value)}
              rows={2} className="input-base w-full resize-none" disabled={saving} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={onClose} className="btn-outline text-sm px-4 py-2">Cancel</button>
            <button type="submit" disabled={saving} className="btn-primary text-sm px-4 py-2 disabled:opacity-60">
              {saving ? 'Saving…' : 'Create student'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

// ─── Page ─────────────────────────────────────────────────────────────────────

export default function StudentsPage() {
  const [students, setStudents]     = useState<StudentListItem[]>([]);
  const [total, setTotal]           = useState(0);
  const [page, setPage]             = useState(0);
  const [search, setSearch]         = useState('');
  const [statusFilter, setStatus]   = useState<StudentStatus | ''>('');
  const [loading, setLoading]       = useState(true);
  const [error, setError]           = useState('');
  const [showModal, setShowModal]   = useState(false);

  const SIZE = 20;

  async function load(pg = page, q = search, st = statusFilter) {
    setLoading(true); setError('');
    try {
      const res = await listStudents({
        page: pg, size: SIZE,
        search: q || undefined,
        status: (st as StudentStatus) || undefined,
      });
      setStudents(res.content);
      setTotal(res.totalElements);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load students.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(0, search, statusFilter); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  function handleSearch(e: React.FormEvent) {
    e.preventDefault();
    setPage(0);
    load(0, search, statusFilter);
  }

  function handleStatusChange(s: StudentStatus | '') {
    setStatus(s); setPage(0);
    load(0, search, s);
  }

  const totalPages = Math.ceil(total / SIZE);

  return (
    <div>
      {/* Header */}
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Students</h1>
          <p className="text-sm text-gray-500">
            {total > 0 ? `${total} student${total !== 1 ? 's' : ''}` : 'Manage your students'}
          </p>
        </div>
        <button onClick={() => setShowModal(true)} className="btn-primary text-sm">
          + Add student
        </button>
      </div>

      {/* Filters */}
      <form onSubmit={handleSearch} className="mb-4 flex flex-wrap gap-2">
        <input
          type="text"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search by name or phone…"
          className="input-base flex-1 min-w-48"
        />
        <select
          value={statusFilter}
          onChange={(e) => handleStatusChange(e.target.value as StudentStatus | '')}
          className="input-base"
        >
          <option value="">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
        </select>
        <button type="submit" className="btn-outline text-sm px-4 py-2">Search</button>
      </form>

      {/* Error */}
      {error && (
        <div className="mb-4 rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
      )}

      {/* Table */}
      <div className="rounded-xl border border-gray-100 bg-white shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-sm text-gray-400">Loading…</div>
        ) : students.length === 0 ? (
          <div className="p-12 text-center">
            {search || statusFilter ? (
              <>
                <p className="text-2xl mb-2">🔍</p>
                <p className="text-sm font-medium text-gray-600">No students match your filter.</p>
                <button onClick={() => { setSearch(''); setStatus(''); load(0, '', ''); }}
                  className="mt-3 text-xs text-indigo-600 hover:underline">Clear filters</button>
              </>
            ) : (
              <>
                <p className="text-3xl mb-2">👥</p>
                <p className="text-sm font-medium text-gray-600">No students yet</p>
                <p className="text-xs text-gray-400 mt-1 mb-4">Add your first student to get started tracking their progress.</p>
                <button onClick={() => setShowModal(true)} className="btn-primary text-sm">+ Add student</button>
              </>
            )}
          </div>
        ) : (
          <table className="w-full text-sm">
            <thead className="border-b border-gray-100 bg-gray-50 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
              <tr>
                <th className="px-5 py-3">Name</th>
                <th className="px-5 py-3">Phone</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3">Joined</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {students.map((s) => (
                <tr key={s.id}
                  onClick={() => window.location.href = `/app/students/${s.id}`}
                  className="cursor-pointer hover:bg-indigo-50 transition-colors">
                  <td className="px-5 py-3">
                    <Link href={`/app/students/${s.id}`}
                      className="font-medium text-gray-900 hover:text-indigo-600"
                      onClick={(e) => e.stopPropagation()}>
                      {s.fullName}
                    </Link>
                  </td>
                  <td className="px-5 py-3 text-gray-500">{s.phone ?? '—'}</td>
                  <td className="px-5 py-3">
                    <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${STATUS_BADGE[s.status as StudentStatus] ?? 'bg-gray-100'}`}>
                      {s.status}
                    </span>
                  </td>
                  <td className="px-5 py-3 text-gray-400">
                    {new Date(s.createdAt).toLocaleDateString()}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="mt-4 flex items-center justify-between text-sm text-gray-500">
          <span>Page {page + 1} of {totalPages}</span>
          <div className="flex gap-2">
            <button
              onClick={() => { const p = page - 1; setPage(p); load(p); }}
              disabled={page === 0}
              className="btn-outline px-3 py-1.5 text-xs disabled:opacity-40"
            >← Prev</button>
            <button
              onClick={() => { const p = page + 1; setPage(p); load(p); }}
              disabled={page >= totalPages - 1}
              className="btn-outline px-3 py-1.5 text-xs disabled:opacity-40"
            >Next →</button>
          </div>
        </div>
      )}

      {/* Create modal */}
      {showModal && (
        <CreateStudentModal
          onClose={() => setShowModal(false)}
          onCreated={(s) => {
            setShowModal(false);
            setStudents((prev) => [s as StudentListItem, ...prev]);
            setTotal((t) => t + 1);
          }}
        />
      )}
    </div>
  );
}
