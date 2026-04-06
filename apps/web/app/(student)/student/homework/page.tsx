'use client';

import { useEffect, useMemo, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import type { UploadedFileRecord } from '@/lib/api/files';
import { submitHomework } from '@/lib/api/homework';
import { useAuth } from '@/lib/auth/use-auth';
import {
  formatFileSize,
  getAcceptedFileTypes,
  getUploadLimitLabel,
  uploadFilesWithBackend,
} from '@/lib/files/upload-client';
import {
  loadStudentHomework,
  type StudentHomeworkItem,
} from '@/lib/student/student-data';
import {
  formatDateTime,
  formatShortDate,
  getStudentProfileId,
} from '@/lib/student/student-utils';

function HomeworkStatusPill({ status }: { status: StudentHomeworkItem['status'] }) {
  const tone =
    status === 'REVIEWED'
      ? 'bg-emerald-50 text-emerald-700'
      : status === 'SUBMITTED'
        ? 'bg-amber-50 text-amber-700'
        : status === 'RETURNED'
          ? 'bg-rose-50 text-rose-700'
          : 'bg-slate-100 text-slate-700';

  return (
    <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${tone}`}>
      {status}
    </span>
  );
}

type PendingSubmissionFile = {
  id: string;
  originalName: string | null;
  fileSize: number | null;
};

function buildPendingFiles(fileIds: string[]): PendingSubmissionFile[] {
  return fileIds.map((id) => ({
    id,
    originalName: null,
    fileSize: null,
  }));
}

function mergePendingFiles(
  current: PendingSubmissionFile[],
  uploaded: UploadedFileRecord[],
): PendingSubmissionFile[] {
  const byId = new Map<string, PendingSubmissionFile>();

  for (const file of current) {
    byId.set(file.id, file);
  }

  for (const file of uploaded) {
    byId.set(file.id, {
      id: file.id,
      originalName: file.originalName,
      fileSize: file.fileSize,
    });
  }

  return Array.from(byId.values());
}

export default function StudentHomeworkPage() {
  const { user } = useAuth();
  const studentId = getStudentProfileId(user);
  const fileAccept = getAcceptedFileTypes('homework_submission');
  const fileLimit = getUploadLimitLabel('homework_submission');

  const [items, setItems] = useState<StudentHomeworkItem[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [pendingFiles, setPendingFiles] = useState<PendingSubmissionFile[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [uploadingFiles, setUploadingFiles] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [uploadError, setUploadError] = useState('');
  const [partialData, setPartialData] = useState(false);
  const [fileInputKey, setFileInputKey] = useState(0);

  async function loadHomework(nextSelectedId?: string | null) {
    if (!studentId) {
      setLoading(false);
      setError('Your student profile is not linked yet.');
      return;
    }

    setLoading(true);
    setError('');
    setNotice('');
    setUploadError('');
    setPartialData(false);

    try {
      const result = await loadStudentHomework(studentId, 20);
      setItems(result.items);
      setPartialData(result.partialData);

      const preservedId =
        nextSelectedId && result.items.some((item) => item.id === nextSelectedId)
          ? nextSelectedId
          : result.items[0]?.id ?? null;

      setSelectedId(preservedId);
    } catch (err) {
      setItems([]);
      setSelectedId(null);
      setPartialData(false);
      setError(
        err instanceof ApiError
          ? err.message
          : 'Could not load your homework right now.',
      );
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadHomework().catch(() => undefined);
  }, [studentId]);

  const selectedItem = useMemo(
    () => items.find((item) => item.id === selectedId) ?? null,
    [items, selectedId],
  );

  useEffect(() => {
    setPendingFiles(buildPendingFiles(selectedItem?.submissionFileIds ?? []));
    setUploadError('');
    setFileInputKey((key) => key + 1);
  }, [selectedItem?.id]);

  async function handleFileSelection(event: React.ChangeEvent<HTMLInputElement>) {
    const files = event.target.files;
    setUploadError('');
    setNotice('');

    if (!files || files.length === 0) {
      return;
    }

    setUploadingFiles(true);
    try {
      const uploaded = await uploadFilesWithBackend(files, 'homework_submission');
      setPendingFiles((prev) => mergePendingFiles(prev, uploaded));
    } catch (err) {
      setUploadError(
        err instanceof ApiError
          ? err.message
          : err instanceof Error
            ? err.message
            : 'Could not upload your files right now.',
      );
    } finally {
      setUploadingFiles(false);
      setFileInputKey((key) => key + 1);
    }
  }

  async function handleSubmit() {
    if (!selectedItem) return;
    if (uploadingFiles) {
      setError('Wait for file uploads to finish before submitting.');
      return;
    }

    setSubmitting(true);
    setError('');
    setNotice('');

    try {
      await submitHomework(selectedItem.id, {
        fileIds: pendingFiles.map((file) => file.id),
      });
      await loadHomework(selectedItem.id);
      setNotice('Homework submission saved.');
    } catch (err) {
      setError(
        err instanceof ApiError
          ? err.message
          : 'Could not submit homework right now.',
      );
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return (
      <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center text-sm text-gray-400 shadow-sm">
        Loading homework...
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-2xl font-semibold text-gray-900">Homework</h2>
          <p className="mt-1 text-sm text-gray-500">
            Review assignments, upload your files, and submit them when you are ready.
          </p>
        </div>
        {partialData ? (
          <p className="text-sm text-amber-600">
            Some homework details could not be fully resolved.
          </p>
        ) : null}
      </div>

      {error ? (
        <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      {notice ? (
        <div className="rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">
          {notice}
        </div>
      ) : null}

      {!error && items.length === 0 ? (
        <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center shadow-sm">
          <h3 className="text-lg font-semibold text-gray-900">No homework yet</h3>
          <p className="mt-2 text-sm text-gray-500">
            Your upcoming assignments will appear here as soon as they are assigned.
          </p>
        </div>
      ) : items.length > 0 ? (
        <div className="grid gap-6 xl:grid-cols-[340px,minmax(0,1fr)]">
          <section className="rounded-3xl border border-gray-100 bg-white p-4 shadow-sm">
            <div className="mb-3">
              <h3 className="text-sm font-semibold uppercase tracking-[0.18em] text-amber-600">
                Assignment List
              </h3>
            </div>
            <div className="space-y-3">
              {items.map((item) => {
                const active = item.id === selectedId;

                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setSelectedId(item.id)}
                    className={`w-full rounded-2xl border px-4 py-3 text-left transition-colors ${
                      active
                        ? 'border-amber-200 bg-amber-50'
                        : 'border-gray-100 bg-white hover:border-gray-200 hover:bg-gray-50'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <p className="text-sm font-semibold text-gray-900">{item.title}</p>
                        <p className="mt-1 text-xs text-gray-500">
                          {formatShortDate(item.assignedDate)}
                          {item.groupName ? ` · ${item.groupName}` : ''}
                        </p>
                      </div>
                      <HomeworkStatusPill status={item.status} />
                    </div>
                  </button>
                );
              })}
            </div>
          </section>

          <section className="rounded-3xl border border-gray-100 bg-white p-5 shadow-sm">
            {selectedItem ? (
              <div className="space-y-6">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-amber-600">
                      Homework Detail
                    </p>
                    <h3 className="mt-1 text-2xl font-semibold text-gray-900">
                      {selectedItem.title}
                    </h3>
                    <p className="mt-1 text-sm text-gray-500">
                      Assigned {formatShortDate(selectedItem.assignedDate)}
                      {selectedItem.groupName ? ` · ${selectedItem.groupName}` : ''}
                    </p>
                  </div>
                  <HomeworkStatusPill status={selectedItem.status} />
                </div>

                <div className="grid gap-4 md:grid-cols-2">
                  <div className="rounded-2xl border border-gray-100 bg-gray-50 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                      Description
                    </p>
                    <p className="mt-3 text-sm text-gray-600">
                      {selectedItem.description || 'No description provided for this homework.'}
                    </p>
                  </div>
                  <div className="rounded-2xl border border-gray-100 bg-gray-50 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                      Submission State
                    </p>
                    <div className="mt-3 space-y-2 text-sm text-gray-600">
                      <p>
                        Submitted:{' '}
                        <span className="font-medium text-gray-900">
                          {formatDateTime(selectedItem.submittedAt)}
                        </span>
                      </p>
                      <p>
                        Reviewed:{' '}
                        <span className="font-medium text-gray-900">
                          {formatDateTime(selectedItem.reviewedAt)}
                        </span>
                      </p>
                      <p>
                        Score:{' '}
                        <span className="font-medium text-gray-900">
                          {selectedItem.score != null ? selectedItem.score : '-'}
                        </span>
                      </p>
                    </div>
                  </div>
                </div>

                {!selectedItem.detailAvailable ? (
                  <div className="rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-700">
                    Detailed homework info is limited right now, but you can still upload files and submit.
                  </div>
                ) : null}

                {selectedItem.teacherComment ? (
                  <div className="rounded-2xl border border-emerald-100 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
                    {selectedItem.teacherComment}
                  </div>
                ) : null}

                <div className="grid gap-4 md:grid-cols-2">
                  <div className="rounded-2xl border border-gray-100 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                      Homework File IDs
                    </p>
                    {selectedItem.attachmentFileIds.length === 0 ? (
                      <p className="mt-3 text-sm text-gray-500">No teacher attachment file IDs.</p>
                    ) : (
                      <div className="mt-3 flex flex-wrap gap-2">
                        {selectedItem.attachmentFileIds.map((fileId) => (
                          <span
                            key={fileId}
                            className="rounded-full bg-gray-100 px-3 py-1 text-xs text-gray-600"
                          >
                            {fileId}
                          </span>
                        ))}
                      </div>
                    )}
                  </div>

                  <div className="rounded-2xl border border-gray-100 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                      Your Submission Files
                    </p>
                    {pendingFiles.length === 0 ? (
                      <p className="mt-3 text-sm text-gray-500">
                        No files selected yet.
                      </p>
                    ) : (
                      <div className="mt-3 space-y-2">
                        {pendingFiles.map((file) => (
                          <div key={file.id} className="flex items-center justify-between gap-3 rounded-xl bg-amber-50 px-3 py-2 text-sm text-amber-800">
                            <div className="min-w-0">
                              <p className="truncate font-medium">
                                {file.originalName || 'Uploaded file'}
                              </p>
                              <p className="truncate text-xs text-amber-700">
                                {file.fileSize != null ? `${formatFileSize(file.fileSize)} · ` : ''}
                                {file.id}
                              </p>
                            </div>
                            <button
                              type="button"
                              onClick={() => setPendingFiles((prev) => prev.filter((item) => item.id !== file.id))}
                              className="text-xs text-amber-700 hover:text-amber-900"
                            >
                              Remove
                            </button>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                </div>

                <div className="rounded-3xl border border-gray-100 bg-gray-50 p-5">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <h4 className="text-lg font-semibold text-gray-900">Submit or update</h4>
                      <p className="mt-1 text-sm text-gray-500">
                        Upload JPG, PNG, WEBP, PDF, DOC, or DOCX files. Max {fileLimit} per file.
                      </p>
                    </div>
                    <HomeworkStatusPill status={selectedItem.status} />
                  </div>

                  <div className="mt-4 space-y-4">
                    <input
                      key={fileInputKey}
                      type="file"
                      multiple
                      accept={fileAccept}
                      onChange={handleFileSelection}
                      disabled={uploadingFiles || submitting}
                      className="block w-full rounded-2xl border border-dashed border-gray-300 bg-white px-4 py-3 text-sm text-gray-600 file:mr-3 file:rounded-lg file:border-0 file:bg-gray-900 file:px-3 file:py-2 file:text-sm file:font-medium file:text-white"
                    />
                    <p className="text-xs text-gray-500">
                      Files upload immediately, then the current file IDs are submitted with your homework.
                    </p>
                    {uploadingFiles ? (
                      <p className="text-sm text-amber-700">Uploading selected files...</p>
                    ) : null}
                    {uploadError ? (
                      <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                        {uploadError}
                      </div>
                    ) : null}
                    <div className="flex flex-wrap items-center justify-between gap-3">
                      <p className="text-xs text-gray-500">
                        Ready file IDs: {pendingFiles.length}
                      </p>
                      <button
                        type="button"
                        onClick={handleSubmit}
                        disabled={submitting || uploadingFiles}
                        className="rounded-xl bg-gray-900 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-60"
                      >
                        {uploadingFiles ? 'Uploading files...' : submitting ? 'Saving...' : 'Submit homework'}
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            ) : null}
          </section>
        </div>
      ) : null}
    </div>
  );
}
