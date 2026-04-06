'use client';

import { useEffect, useRef, useState } from 'react';
import {
  listHomework,
  getHomework,
  createHomework,
  deleteHomework,
  reviewSubmission,
  type HomeworkListItem,
  type HomeworkDetail,
  type HomeworkSubmission,
  type HomeworkStatus,
} from '@/lib/api/homework';
import { listGroups, type GroupListItem } from '@/lib/api/groups';
import { listStudents, type StudentListItem } from '@/lib/api/students';
import { ApiError } from '@/lib/api/client';
import type { UploadedFileRecord } from '@/lib/api/files';
import {
  formatFileSize,
  getAcceptedFileTypes,
  getUploadLimitLabel,
  mergeUploadedFiles,
  uploadFilesWithBackend,
} from '@/lib/files/upload-client';

// ─── Constants ────────────────────────────────────────────────────────────────

const STATUS_BADGE: Record<HomeworkStatus, string> = {
  ASSIGNED:  'bg-blue-50 text-blue-700',
  SUBMITTED: 'bg-yellow-50 text-yellow-700',
  REVIEWED:  'bg-green-50 text-green-700',
  RETURNED:  'bg-red-50 text-red-600',
};

function fmtDate(s: string) {
  return new Date(s + 'T00:00:00').toLocaleDateString('en-US', {
    month: 'short', day: 'numeric', year: 'numeric',
  });
}

// ─── Create Modal ─────────────────────────────────────────────────────────────

function CreateHomeworkModal({
  groups,
  students,
  onClose,
  onCreated,
}: {
  groups: GroupListItem[];
  students: StudentListItem[];
  onClose: () => void;
  onCreated: (h: HomeworkListItem) => void;
}) {
  const [title,       setTitle]       = useState('');
  const [description, setDescription] = useState('');
  const [target,      setTarget]      = useState<'group' | 'student'>('group');
  const [groupId,     setGroupId]     = useState('');
  const [studentId,   setStudentId]   = useState('');
  const [assignedDate,setAssignedDate]= useState('');
  const [attachments, setAttachments] = useState<UploadedFileRecord[]>([]);
  const [attachmentError, setAttachmentError] = useState('');
  const [uploadingAttachments, setUploadingAttachments] = useState(false);
  const [fileInputKey, setFileInputKey] = useState(0);
  const [error,       setError]       = useState('');
  const [saving,      setSaving]      = useState(false);
  const titleRef = useRef<HTMLInputElement>(null);
  const attachmentAccept = getAcceptedFileTypes('homework_attachment');
  const attachmentLimit = getUploadLimitLabel('homework_attachment');

  useEffect(() => { titleRef.current?.focus(); }, []);

  async function handleAttachmentSelection(event: React.ChangeEvent<HTMLInputElement>) {
    const files = event.target.files;
    setAttachmentError('');

    if (!files || files.length === 0) {
      return;
    }

    setUploadingAttachments(true);
    try {
      const uploaded = await uploadFilesWithBackend(files, 'homework_attachment');
      setAttachments((prev) => mergeUploadedFiles(prev, uploaded));
    } catch (err) {
      setAttachmentError(
        err instanceof ApiError
          ? err.message
          : err instanceof Error
            ? err.message
            : 'Could not upload attachment files.',
      );
    } finally {
      setUploadingAttachments(false);
      setFileInputKey((key) => key + 1);
    }
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    if (!title.trim()) { setError('Title is required.'); return; }
    if (target === 'group'   && !groupId)   { setError('Select a group.'); return; }
    if (target === 'student' && !studentId) { setError('Select a student.'); return; }
    if (uploadingAttachments) { setError('Wait for attachment uploads to finish.'); return; }

    setSaving(true);
    try {
      const hw = await createHomework({
        title: title.trim(),
        description: description.trim() || undefined,
        groupId:   target === 'group'   ? groupId   : undefined,
        studentId: target === 'student' ? studentId : undefined,
        assignedDate: assignedDate || undefined,
        attachmentFileIds: attachments.map((file) => file.id),
      });
      onCreated(hw as HomeworkListItem);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not create homework.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
      <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
        <h2 className="mb-4 text-lg font-semibold text-gray-900">Create homework</h2>
        {error && (
          <div className="mb-3 rounded-lg bg-red-50 border border-red-200 px-4 py-2 text-sm text-red-700">{error}</div>
        )}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Title *</label>
            <input ref={titleRef} value={title} onChange={(e) => setTitle(e.target.value)}
              className="input-base w-full" placeholder="Chapter 4 exercises" disabled={saving} />
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Description</label>
            <textarea value={description} onChange={(e) => setDescription(e.target.value)}
              rows={2} className="input-base w-full resize-none" disabled={saving}
              placeholder="Optional instructions…" />
          </div>

          {/* Target toggle */}
          <div>
            <label className="mb-2 block text-xs font-medium text-gray-600">Assign to *</label>
            <div className="flex gap-2 mb-2">
              {(['group', 'student'] as const).map((t) => (
                <button key={t} type="button"
                  onClick={() => setTarget(t)}
                  className={`rounded-full px-4 py-1.5 text-xs font-medium border transition-colors ${
                    target === t
                      ? 'bg-indigo-600 text-white border-indigo-600'
                      : 'bg-white text-gray-500 border-gray-200 hover:border-indigo-300'
                  }`}>
                  {t === 'group' ? 'Group' : 'Individual student'}
                </button>
              ))}
            </div>
            {target === 'group' ? (
              <select value={groupId} onChange={(e) => setGroupId(e.target.value)}
                className="input-base w-full" disabled={saving}>
                <option value="">Select group…</option>
                {groups.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
              </select>
            ) : (
              <select value={studentId} onChange={(e) => setStudentId(e.target.value)}
                className="input-base w-full" disabled={saving}>
                <option value="">Select student…</option>
                {students.map((s) => <option key={s.id} value={s.id}>{s.fullName}</option>)}
              </select>
            )}
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Assigned date (optional)</label>
            <input type="date" value={assignedDate} onChange={(e) => setAssignedDate(e.target.value)}
              className="input-base w-full" disabled={saving} />
            <p className="mt-1 text-xs text-gray-400">Defaults to today if left blank.</p>
          </div>

          <div>
            <div className="mb-1 flex flex-wrap items-center justify-between gap-2">
              <label className="block text-xs font-medium text-gray-600">Attachments</label>
              <span className="text-xs text-gray-400">
                JPG, PNG, WEBP, PDF, DOC, DOCX · Max {attachmentLimit}
              </span>
            </div>
            <input
              key={fileInputKey}
              type="file"
              multiple
              accept={attachmentAccept}
              onChange={handleAttachmentSelection}
              disabled={saving || uploadingAttachments}
              className="block w-full rounded-xl border border-dashed border-gray-300 bg-gray-50 px-3 py-3 text-sm text-gray-600 file:mr-3 file:rounded-lg file:border-0 file:bg-white file:px-3 file:py-2 file:text-sm file:font-medium file:text-gray-700"
            />
            <p className="mt-1 text-xs text-gray-400">
              Files upload immediately and the returned file IDs are attached to this homework request.
            </p>
            {uploadingAttachments ? (
              <p className="mt-2 text-xs text-indigo-600">Uploading attachments...</p>
            ) : null}
            {attachmentError ? (
              <p className="mt-2 text-xs text-red-600">{attachmentError}</p>
            ) : null}
            {attachments.length > 0 ? (
              <div className="mt-3 space-y-2 rounded-xl border border-gray-100 bg-gray-50 p-3">
                {attachments.map((file) => (
                  <div key={file.id} className="flex items-center justify-between gap-3 rounded-lg bg-white px-3 py-2 text-sm">
                    <div className="min-w-0">
                      <p className="truncate font-medium text-gray-800">{file.originalName}</p>
                      <p className="text-xs text-gray-400">{formatFileSize(file.fileSize)} · {file.id}</p>
                    </div>
                    <button
                      type="button"
                      onClick={() => setAttachments((prev) => prev.filter((item) => item.id !== file.id))}
                      className="text-xs text-gray-400 hover:text-gray-700"
                    >
                      Remove
                    </button>
                  </div>
                ))}
              </div>
            ) : null}
          </div>

          <div className="flex justify-end gap-2 pt-1">
            <button type="button" onClick={onClose} className="btn-outline text-sm px-4 py-2">Cancel</button>
            <button type="submit" disabled={saving || uploadingAttachments} className="btn-primary text-sm px-4 py-2 disabled:opacity-60">
              {uploadingAttachments ? 'Uploading files…' : saving ? 'Creating…' : 'Create homework'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

// ─── Submission row with inline review ───────────────────────────────────────

function SubmissionRow({ sub, onReviewed }: { sub: HomeworkSubmission; onReviewed: (updated: HomeworkSubmission) => void }) {
  const [open,    setOpen]    = useState(false);
  const [status,  setStatus]  = useState<'REVIEWED' | 'RETURNED'>('REVIEWED');
  const [score,   setScore]   = useState(sub.score != null ? String(sub.score) : '');
  const [comment, setComment] = useState(sub.teacherComment ?? '');
  const [saving,  setSaving]  = useState(false);
  const [error,   setError]   = useState('');

  const canReview = sub.status === 'SUBMITTED' || sub.status === 'REVIEWED' || sub.status === 'RETURNED';

  async function handleReview(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true); setError('');
    try {
      const updated = await reviewSubmission(sub.id, {
        status,
        score: score ? parseFloat(score) : undefined,
        teacherComment: comment.trim() || undefined,
      });
      onReviewed(updated);
      setOpen(false);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Review failed.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="border-b border-gray-50 last:border-0">
      <div className="flex items-center justify-between px-4 py-3">
        <div>
          <p className="text-sm font-medium text-gray-800">
            {sub.studentFirstName} {sub.studentLastName}
          </p>
          <p className="text-xs text-gray-400">
            {sub.submittedAt ? `Submitted ${fmtDate(sub.submittedAt.slice(0,10))}` : 'Not submitted'}
            {sub.score != null && <span className="ml-2">· Score: {String(sub.score)}</span>}
          </p>
        </div>
        <div className="flex items-center gap-2">
          <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${STATUS_BADGE[sub.status as HomeworkStatus] ?? 'bg-gray-100 text-gray-500'}`}>
            {sub.status}
          </span>
          {canReview && (
            <button onClick={() => setOpen(!open)}
              className="text-xs text-indigo-600 hover:underline">
              {open ? 'Cancel' : 'Review'}
            </button>
          )}
        </div>
      </div>
      {open && (
        <form onSubmit={handleReview} className="bg-gray-50 px-4 pb-3 space-y-2">
          {error && <p className="text-xs text-red-600">{error}</p>}
          <div className="flex flex-wrap gap-2 items-end">
            <div>
              <label className="mb-0.5 block text-xs text-gray-500">Outcome</label>
              <select value={status} onChange={(e) => setStatus(e.target.value as 'REVIEWED' | 'RETURNED')}
                className="input-base text-xs py-1.5" disabled={saving}>
                <option value="REVIEWED">Reviewed ✓</option>
                <option value="RETURNED">Returned (needs redo)</option>
              </select>
            </div>
            <div>
              <label className="mb-0.5 block text-xs text-gray-500">Score</label>
              <input type="number" value={score} onChange={(e) => setScore(e.target.value)}
                className="input-base w-24 text-xs py-1.5" placeholder="optional" disabled={saving} />
            </div>
            <div className="flex-1 min-w-32">
              <label className="mb-0.5 block text-xs text-gray-500">Comment</label>
              <input value={comment} onChange={(e) => setComment(e.target.value)}
                className="input-base w-full text-xs py-1.5" placeholder="optional" disabled={saving} />
            </div>
            <button type="submit" disabled={saving}
              className="btn-primary text-xs px-3 py-1.5 disabled:opacity-60">
              {saving ? '…' : 'Save'}
            </button>
          </div>
        </form>
      )}
    </div>
  );
}

// ─── Detail Panel ─────────────────────────────────────────────────────────────

function HomeworkDetailPanel({
  id,
  onClose,
  onDeleted,
}: { id: string; onClose: () => void; onDeleted: (id: string) => void }) {
  const [hw,      setHw]      = useState<HomeworkDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState('');
  const [deleting,setDeleting]= useState(false);

  useEffect(() => {
    getHomework(id)
      .then(setHw)
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load.'))
      .finally(() => setLoading(false));
  }, [id]);

  async function handleDelete() {
    if (!confirm('Delete this homework? This cannot be undone.')) return;
    setDeleting(true);
    try {
      await deleteHomework(id);
      onDeleted(id);
    } catch {
      setDeleting(false);
    }
  }

  function handleSubmissionReviewed(updated: HomeworkSubmission) {
    setHw((prev) => prev ? {
      ...prev,
      submissions: prev.submissions.map((s) => s.id === updated.id ? updated : s),
    } : prev);
  }

  return (
    <div className="fixed inset-y-0 right-0 z-40 flex w-full max-w-lg flex-col border-l border-gray-100 bg-white shadow-2xl">
      {/* Header */}
      <div className="flex items-center justify-between border-b border-gray-100 px-5 py-4">
        <h2 className="font-semibold text-gray-900">Homework detail</h2>
        <div className="flex items-center gap-3">
          {hw && (
            <button onClick={handleDelete} disabled={deleting}
              className="text-xs text-red-400 hover:text-red-600 disabled:opacity-50">
              {deleting ? 'Deleting…' : 'Delete'}
            </button>
          )}
          <button onClick={onClose} className="text-gray-400 hover:text-gray-700 text-xl leading-none">×</button>
        </div>
      </div>

      <div className="flex-1 overflow-y-auto p-5">
        {loading ? (
          <div className="flex h-32 items-center justify-center text-sm text-gray-400">Loading…</div>
        ) : error ? (
          <div className="rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
        ) : hw ? (
          <div className="space-y-5">
            {/* Info */}
            <div>
              <h3 className="font-semibold text-gray-900 mb-1">{hw.title}</h3>
              <div className="space-y-1 text-xs text-gray-500">
                <p>📅 Assigned: {fmtDate(hw.assignedDate)}</p>
                <p>🎯 Target: {hw.groupName ?? hw.studentFullName ?? '—'}</p>
                {hw.description && <p className="mt-2 text-gray-700 text-sm">{hw.description}</p>}
              </div>
            </div>

            {/* Submissions */}
            <div>
              <div className="mb-2 flex items-center justify-between">
                <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">
                  Submissions ({hw.submissionCount})
                </p>
              </div>
              {hw.submissions.length === 0 ? (
                <p className="text-sm text-gray-400">No submissions yet.</p>
              ) : (
                <div className="rounded-xl border border-gray-100 bg-white overflow-hidden">
                  {hw.submissions.map((sub) => (
                    <SubmissionRow key={sub.id} sub={sub} onReviewed={handleSubmissionReviewed} />
                  ))}
                </div>
              )}
            </div>
          </div>
        ) : null}
      </div>
    </div>
  );
}

// ─── Page ─────────────────────────────────────────────────────────────────────

export default function HomeworkPage() {
  const [homework,    setHomework]   = useState<HomeworkListItem[]>([]);
  const [total,       setTotal]      = useState(0);
  const [page,        setPage]       = useState(0);
  const [loading,     setLoading]    = useState(true);
  const [error,       setError]      = useState('');
  const [showCreate,  setShowCreate] = useState(false);
  const [activeId,    setActiveId]   = useState<string | null>(null);
  const [groups,      setGroups]     = useState<GroupListItem[]>([]);
  const [students,    setStudents]   = useState<StudentListItem[]>([]);
  const [filterGroup,  setFilterGroup]  = useState('');
  const [filterStudent,setFilterStudent]= useState('');

  const SIZE = 20;

  // Load supporting data
  useEffect(() => {
    Promise.allSettled([
      listGroups({ size: 200 }),
      listStudents({ status: 'ACTIVE', size: 200 }),
    ]).then(([g, s]) => {
      if (g.status === 'fulfilled') setGroups(g.value.content);
      if (s.status === 'fulfilled') setStudents(s.value.content);
    });
  }, []);

  async function load(pg = page, gId = filterGroup, sId = filterStudent) {
    setLoading(true); setError('');
    try {
      const res = await listHomework({
        page: pg, size: SIZE,
        groupId:   gId  || undefined,
        studentId: sId  || undefined,
      });
      setHomework(res.content);
      setTotal(res.totalElements);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load homework.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const totalPages = Math.ceil(total / SIZE);

  return (
    <div>
      {/* Header */}
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Homework</h1>
          <p className="text-sm text-gray-500">{total > 0 ? `${total} assignment${total !== 1 ? 's' : ''}` : 'Assign and track homework'}</p>
        </div>
        <button onClick={() => setShowCreate(true)} className="btn-primary text-sm">
          + Create homework
        </button>
      </div>

      {/* Filters */}
      <div className="mb-4 flex flex-wrap gap-2">
        <select value={filterGroup} onChange={(e) => { setFilterGroup(e.target.value); setPage(0); load(0, e.target.value, filterStudent); }}
          className="input-base">
          <option value="">All groups</option>
          {groups.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
        </select>
        <select value={filterStudent} onChange={(e) => { setFilterStudent(e.target.value); setPage(0); load(0, filterGroup, e.target.value); }}
          className="input-base">
          <option value="">All students</option>
          {students.map((s) => <option key={s.id} value={s.id}>{s.fullName}</option>)}
        </select>
        {(filterGroup || filterStudent) && (
          <button onClick={() => { setFilterGroup(''); setFilterStudent(''); setPage(0); load(0, '', ''); }}
            className="text-xs text-gray-400 hover:text-gray-700">
            ✕ Clear
          </button>
        )}
      </div>

      {error && (
        <div className="mb-4 rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
      )}

      {/* List */}
      <div className="rounded-xl border border-gray-100 bg-white shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-sm text-gray-400">Loading…</div>
        ) : homework.length === 0 ? (
          <div className="p-12 text-center">
            <p className="mb-1 text-3xl">📝</p>
            <p className="text-sm font-medium text-gray-600">No homework yet</p>
            <p className="text-sm text-gray-400">Create your first assignment to get started.</p>
          </div>
        ) : (
          <table className="w-full text-sm">
            <thead className="border-b border-gray-100 bg-gray-50 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
              <tr>
                <th className="px-5 py-3">Title</th>
                <th className="px-5 py-3">Assigned to</th>
                <th className="px-5 py-3">Date</th>
                <th className="px-5 py-3 text-right">Submissions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {homework.map((hw) => (
                <tr key={hw.id}
                  onClick={() => setActiveId(hw.id)}
                  className="cursor-pointer hover:bg-indigo-50 transition-colors">
                  <td className="px-5 py-3 font-medium text-gray-900">{hw.title}</td>
                  <td className="px-5 py-3 text-gray-500">
                    {hw.groupName ? (
                      <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-xs font-medium text-indigo-700">
                        Group: {hw.groupName}
                      </span>
                    ) : hw.studentFullName ? (
                      <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs text-gray-600">
                        {hw.studentFullName}
                      </span>
                    ) : '—'}
                  </td>
                  <td className="px-5 py-3 text-gray-400">{fmtDate(hw.assignedDate)}</td>
                  <td className="px-5 py-3 text-right">
                    <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${hw.submissionCount > 0 ? 'bg-yellow-50 text-yellow-700' : 'bg-gray-100 text-gray-400'}`}>
                      {hw.submissionCount}
                    </span>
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
            <button onClick={() => { const p = page - 1; setPage(p); load(p); }} disabled={page === 0}
              className="btn-outline px-3 py-1.5 text-xs disabled:opacity-40">← Prev</button>
            <button onClick={() => { const p = page + 1; setPage(p); load(p); }} disabled={page >= totalPages - 1}
              className="btn-outline px-3 py-1.5 text-xs disabled:opacity-40">Next →</button>
          </div>
        </div>
      )}

      {/* Backdrop for detail panel */}
      {activeId && (
        <>
          <div className="fixed inset-0 z-30 bg-black/10" onClick={() => setActiveId(null)} />
          <HomeworkDetailPanel
            id={activeId}
            onClose={() => setActiveId(null)}
            onDeleted={(deletedId) => {
              setHomework((prev) => prev.filter((h) => h.id !== deletedId));
              setTotal((t) => t - 1);
              setActiveId(null);
            }}
          />
        </>
      )}

      {/* Create modal */}
      {showCreate && (
        <CreateHomeworkModal
          groups={groups}
          students={students}
          onClose={() => setShowCreate(false)}
          onCreated={(hw) => {
            setShowCreate(false);
            setHomework((prev) => [hw, ...prev]);
            setTotal((t) => t + 1);
          }}
        />
      )}
    </div>
  );
}

