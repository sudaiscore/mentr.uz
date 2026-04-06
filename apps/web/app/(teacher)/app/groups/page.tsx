'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';

import {
  listGroups,
  createGroup,
  type GroupListItem,
  type PaymentDueType,
  type SchedulePayload,
} from '@/lib/api/groups';
import { ApiError } from '@/lib/api/client';

const WEEKDAY_LABELS = ['', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];
const PAYMENT_DUE_LABELS: Record<PaymentDueType, string> = {
  BEGINNING_OF_MONTH: 'Start of month',
  END_OF_MONTH:       'End of month',
  PER_LESSON:         'Per lesson',
};

// ─── Create Group Modal ───────────────────────────────────────────────────────

function CreateGroupModal({
  onClose,
  onCreated,
}: {
  onClose: () => void;
  onCreated: (g: GroupListItem) => void;
}) {
  const [name,           setName]           = useState('');
  const [monthlyFee,     setMonthlyFee]     = useState('');
  const [paymentDueType, setPaymentDueType] = useState<PaymentDueType>('BEGINNING_OF_MONTH');
  const [duration,       setDuration]       = useState('120');
  const [notes,          setNotes]          = useState('');
  const [schedules,      setSchedules]      = useState<SchedulePayload[]>([
    { weekday: 1, startTime: '09:00', endTime: '11:00' },
  ]);
  const [error,  setError]  = useState('');
  const [saving, setSaving] = useState(false);
  const nameRef = useRef<HTMLInputElement>(null);

  useEffect(() => { nameRef.current?.focus(); }, []);

  function addSchedule() {
    setSchedules((prev) => [...prev, { weekday: 1, startTime: '09:00', endTime: '11:00' }]);
  }
  function removeSchedule(i: number) {
    setSchedules((prev) => prev.filter((_, idx) => idx !== i));
  }
  function updateSchedule(i: number, field: keyof SchedulePayload, val: string | number) {
    setSchedules((prev) => prev.map((s, idx) => idx === i ? { ...s, [field]: val } : s));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    if (!name.trim())    { setError('Group name is required.'); return; }
    if (!monthlyFee || parseFloat(monthlyFee) <= 0) { setError('Monthly fee must be > 0.'); return; }
    if (schedules.length === 0) { setError('At least one schedule is required.'); return; }

    setSaving(true);
    try {
      const group = await createGroup({
        name: name.trim(),
        monthlyFee: parseFloat(monthlyFee),
        paymentDueType,
        lessonDurationMinutes: parseInt(duration) || 120,
        notes: notes.trim() || undefined,
        schedules,
      });
      onCreated(group as GroupListItem);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not create group.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/30 p-4 pt-8">
      <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
        <h2 className="mb-4 text-lg font-semibold text-gray-900">Create group</h2>
        {error && (
          <div className="mb-3 rounded-lg bg-red-50 border border-red-200 px-4 py-2 text-sm text-red-700">{error}</div>
        )}
        <form onSubmit={handleSubmit} className="space-y-4">
          {/* Name */}
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Group name *</label>
            <input ref={nameRef} value={name} onChange={(e) => setName(e.target.value)}
              className="input-base w-full" placeholder="Advanced Math – Group A" disabled={saving} />
          </div>

          {/* Fee + Due type */}
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Monthly fee (UZS) *</label>
              <input type="number" min="0.01" step="1000" value={monthlyFee}
                onChange={(e) => setMonthlyFee(e.target.value)}
                className="input-base w-full" placeholder="500000" disabled={saving} />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Payment due *</label>
              <select value={paymentDueType} onChange={(e) => setPaymentDueType(e.target.value as PaymentDueType)}
                className="input-base w-full" disabled={saving}>
                {Object.entries(PAYMENT_DUE_LABELS).map(([k, v]) => (
                  <option key={k} value={k}>{v}</option>
                ))}
              </select>
            </div>
          </div>

          {/* Duration + Notes */}
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Lesson duration (min)</label>
              <input type="number" min="1" value={duration} onChange={(e) => setDuration(e.target.value)}
                className="input-base w-full" disabled={saving} />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Notes</label>
              <input value={notes} onChange={(e) => setNotes(e.target.value)}
                className="input-base w-full" disabled={saving} />
            </div>
          </div>

          {/* Schedules */}
          <div>
            <div className="mb-2 flex items-center justify-between">
              <label className="text-xs font-medium text-gray-600">Weekly schedules *</label>
              <button type="button" onClick={addSchedule}
                className="text-xs text-indigo-600 hover:underline">+ Add slot</button>
            </div>
            <div className="space-y-2">
              {schedules.map((s, i) => (
                <div key={i} className="flex gap-2 items-center">
                  <select value={s.weekday}
                    onChange={(e) => updateSchedule(i, 'weekday', parseInt(e.target.value))}
                    className="input-base flex-1" disabled={saving}>
                    {WEEKDAY_LABELS.slice(1).map((label, idx) => (
                      <option key={idx + 1} value={idx + 1}>{label}</option>
                    ))}
                  </select>
                  <input type="time" value={s.startTime}
                    onChange={(e) => updateSchedule(i, 'startTime', e.target.value)}
                    className="input-base w-28" disabled={saving} />
                  <span className="text-gray-400 text-xs">–</span>
                  <input type="time" value={s.endTime}
                    onChange={(e) => updateSchedule(i, 'endTime', e.target.value)}
                    className="input-base w-28" disabled={saving} />
                  {schedules.length > 1 && (
                    <button type="button" onClick={() => removeSchedule(i)}
                      className="text-red-400 hover:text-red-600 text-xs">✕</button>
                  )}
                </div>
              ))}
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={onClose} className="btn-outline text-sm px-4 py-2">Cancel</button>
            <button type="submit" disabled={saving} className="btn-primary text-sm px-4 py-2 disabled:opacity-60">
              {saving ? 'Creating…' : 'Create group'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

// ─── Group Card ───────────────────────────────────────────────────────────────

function GroupCard({ g }: { g: GroupListItem }) {
  return (
    <Link href={`/app/groups/${g.id}`}
      className="block rounded-xl border border-gray-100 bg-white p-5 shadow-sm hover:border-indigo-200 hover:shadow transition-all">
      <div className="mb-3 flex items-start justify-between gap-2">
        <h3 className="font-semibold text-gray-900 text-sm leading-snug">{g.name}</h3>
        <span className={`shrink-0 rounded-full px-2 py-0.5 text-xs font-medium ${
          g.status === 'ACTIVE' ? 'bg-green-50 text-green-700' : 'bg-gray-100 text-gray-500'
        }`}>
          {g.status}
        </span>
      </div>
      <div className="space-y-1 text-xs text-gray-500">
        <p>👥 {g.activeStudentCount} student{g.activeStudentCount !== 1 ? 's' : ''}</p>
        <p>💳 {Number(g.monthlyFee).toLocaleString()} UZS / mo</p>
        <p>🕐 {g.lessonDurationMinutes} min lessons</p>
        <p>📆 {PAYMENT_DUE_LABELS[g.paymentDueType as PaymentDueType] ?? g.paymentDueType}</p>
      </div>
    </Link>
  );
}

// ─── Page ─────────────────────────────────────────────────────────────────────

export default function GroupsPage() {
  const [groups,     setGroups]     = useState<GroupListItem[]>([]);
  const [total,      setTotal]      = useState(0);
  const [loading,    setLoading]    = useState(true);
  const [error,      setError]      = useState('');
  const [showModal,  setShowModal]  = useState(false);

  async function load() {
    setLoading(true); setError('');
    try {
      const res = await listGroups({ size: 100 });
      setGroups(res.content);
      setTotal(res.totalElements);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load groups.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Groups</h1>
          <p className="text-sm text-gray-500">
            {total > 0 ? `${total} group${total !== 1 ? 's' : ''}` : 'Organize students into groups for lessons.'}
          </p>
        </div>
        <button onClick={() => setShowModal(true)} className="btn-primary text-sm">
          + Create group
        </button>
      </div>

      {error && (
        <div className="mb-4 rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
      )}

      {loading ? (
        <div className="rounded-xl border border-gray-100 bg-white p-12 text-center text-sm text-gray-400 shadow-sm">Loading…</div>
      ) : groups.length === 0 ? (
        <div className="rounded-xl border border-gray-100 bg-white p-12 text-center shadow-sm">
          <p className="mb-2 text-3xl">🏫</p>
          <p className="text-sm font-medium text-gray-600">No groups yet</p>
          <p className="text-xs text-gray-400 mt-1 mb-4">Create your first group to start organizing students and generating lessons.</p>
          <button onClick={() => setShowModal(true)} className="btn-primary text-sm">+ Create group</button>
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {groups.map((g) => <GroupCard key={g.id} g={g} />)}
        </div>
      )}

      {showModal && (
        <CreateGroupModal
          onClose={() => setShowModal(false)}
          onCreated={(g) => {
            setShowModal(false);
            setGroups((prev) => [g, ...prev]);
            setTotal((t) => t + 1);
          }}
        />
      )}
    </div>
  );
}
