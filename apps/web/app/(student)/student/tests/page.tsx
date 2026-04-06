'use client';

import { useEffect, useMemo, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { getTestRanking, type TestRankingItem } from '@/lib/api/tests';
import { useAuth } from '@/lib/auth/use-auth';
import {
  loadStudentTests,
  type StudentTestItem,
} from '@/lib/student/student-data';
import {
  formatShortDate,
  getStudentProfileId,
} from '@/lib/student/student-utils';

function RankBadge({ value }: { value: number | null }) {
  return (
    <span className="rounded-full bg-amber-50 px-2.5 py-1 text-xs font-medium text-amber-700">
      {value != null ? `Rank #${value}` : 'No rank'}
    </span>
  );
}

export default function StudentTestsPage() {
  const { user } = useAuth();
  const studentId = getStudentProfileId(user);

  const [items, setItems] = useState<StudentTestItem[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [rankingPreview, setRankingPreview] = useState<TestRankingItem[]>([]);
  const [rankingError, setRankingError] = useState('');
  const [loading, setLoading] = useState(true);
  const [rankingLoading, setRankingLoading] = useState(false);
  const [error, setError] = useState('');
  const [partialData, setPartialData] = useState(false);

  useEffect(() => {
    let cancelled = false;

    async function loadTests() {
      if (!studentId) {
        setLoading(false);
        setError('Your student profile is not linked yet.');
        return;
      }

      setLoading(true);
      setError('');
      setPartialData(false);

      try {
        const result = await loadStudentTests(studentId, 20);
        if (cancelled) return;

        setItems(result.items);
        setSelectedId(result.items[0]?.id ?? null);
        setPartialData(result.partialData);
      } catch (err) {
        if (!cancelled) {
          setItems([]);
          setSelectedId(null);
          setPartialData(false);
          setError(
            err instanceof ApiError
              ? err.message
              : 'Could not load your tests right now.',
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadTests().catch(() => undefined);

    return () => {
      cancelled = true;
    };
  }, [studentId]);

  const selectedItem = useMemo(
    () => items.find((item) => item.id === selectedId) ?? null,
    [items, selectedId],
  );

  useEffect(() => {
    let cancelled = false;

    async function loadRankingPreview() {
      if (!selectedItem) {
        setRankingPreview([]);
        setRankingError('');
        return;
      }

      setRankingLoading(true);
      setRankingError('');

      try {
        const ranking = await getTestRanking(selectedItem.id);
        if (!cancelled) {
          setRankingPreview(ranking);
        }
      } catch (err) {
        if (!cancelled) {
          setRankingPreview([]);
          setRankingError(
            err instanceof ApiError
              ? err.message
              : 'Ranking preview is unavailable for this test.',
          );
        }
      } finally {
        if (!cancelled) {
          setRankingLoading(false);
        }
      }
    }

    loadRankingPreview().catch(() => undefined);

    return () => {
      cancelled = true;
    };
  }, [selectedItem?.id]);

  if (loading) {
    return (
      <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center text-sm text-gray-400 shadow-sm">
        Loading tests...
      </div>
    );
  }

  const selectedRankingRow =
    rankingPreview.find((item) => item.studentId === studentId) ?? null;
  const rankingPreviewRows =
    selectedRankingRow &&
    !rankingPreview.slice(0, 5).some((item) => item.studentId === studentId)
      ? [...rankingPreview.slice(0, 5), selectedRankingRow]
      : rankingPreview.slice(0, 5);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-2xl font-semibold text-gray-900">Tests</h2>
          <p className="mt-1 text-sm text-gray-500">
            Review your test scores, teacher comments, and rank when available.
          </p>
        </div>
        {partialData ? (
          <p className="text-sm text-amber-600">
            Some test details could not be fully resolved.
          </p>
        ) : null}
      </div>

      {error ? (
        <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      {!error && items.length === 0 ? (
        <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center shadow-sm">
          <h3 className="text-lg font-semibold text-gray-900">No tests yet</h3>
          <p className="mt-2 text-sm text-gray-500">
            Your test results will appear here after a teacher records them.
          </p>
        </div>
      ) : items.length > 0 ? (
        <div className="grid gap-6 xl:grid-cols-[340px,minmax(0,1fr)]">
          <section className="rounded-3xl border border-gray-100 bg-white p-4 shadow-sm">
            <div className="mb-3">
              <h3 className="text-sm font-semibold uppercase tracking-[0.18em] text-amber-600">
                Test List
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
                          {formatShortDate(item.testDate)}
                          {item.groupName ? ` · ${item.groupName}` : ''}
                        </p>
                      </div>
                      <div className="text-right">
                        <p className="text-sm font-semibold text-gray-900">{item.scoreLabel}</p>
                        <p className="mt-1 text-xs text-gray-500">{item.rankLabel ?? 'No rank'}</p>
                      </div>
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
                      Test Detail
                    </p>
                    <h3 className="mt-1 text-2xl font-semibold text-gray-900">
                      {selectedItem.title}
                    </h3>
                    <p className="mt-1 text-sm text-gray-500">
                      {formatShortDate(selectedItem.testDate)}
                      {selectedItem.groupName ? ` · ${selectedItem.groupName}` : ''}
                    </p>
                  </div>
                  <RankBadge value={selectedItem.rankNumber} />
                </div>

                <div className="grid gap-4 md:grid-cols-3">
                  <div className="rounded-2xl border border-gray-100 bg-gray-50 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                      Score
                    </p>
                    <p className="mt-3 text-2xl font-semibold text-gray-900">
                      {selectedItem.scoreLabel}
                    </p>
                    <p className="mt-2 text-xs text-gray-500">
                      Max {selectedItem.maxScore}
                    </p>
                  </div>
                  <div className="rounded-2xl border border-gray-100 bg-gray-50 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                      Mode
                    </p>
                    <p className="mt-3 text-2xl font-semibold text-gray-900">
                      {selectedItem.mode}
                    </p>
                    <p className="mt-2 text-xs text-gray-500">
                      {selectedItem.gradingType} grading
                    </p>
                  </div>
                  <div className="rounded-2xl border border-gray-100 bg-gray-50 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                      Ranking
                    </p>
                    <p className="mt-3 text-2xl font-semibold text-gray-900">
                      {selectedItem.rankLabel ?? '-'}
                    </p>
                    <p className="mt-2 text-xs text-gray-500">
                      Based on recorded results
                    </p>
                  </div>
                </div>

                {!selectedItem.detailAvailable ? (
                  <div className="rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-700">
                    Detailed test info is limited right now.
                  </div>
                ) : null}

                {selectedItem.teacherComment ? (
                  <div className="rounded-2xl border border-emerald-100 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
                    {selectedItem.teacherComment}
                  </div>
                ) : null}

                <div className="rounded-2xl border border-gray-100 p-4">
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                    Teacher Notes
                  </p>
                  <p className="mt-3 text-sm text-gray-600">
                    {selectedItem.notes || 'No extra notes for this test.'}
                  </p>
                </div>

                <div className="rounded-3xl border border-gray-100 bg-gray-50 p-5">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <h4 className="text-lg font-semibold text-gray-900">Ranking preview</h4>
                      <p className="mt-1 text-sm text-gray-500">
                        Top positions for this test when ranking data is available.
                      </p>
                    </div>
                    {selectedRankingRow ? <RankBadge value={selectedRankingRow.rank} /> : null}
                  </div>

                  {rankingError ? (
                    <div className="mt-4 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-700">
                      {rankingError}
                    </div>
                  ) : rankingLoading ? (
                    <p className="mt-4 text-sm text-gray-500">Loading ranking preview...</p>
                  ) : rankingPreviewRows.length === 0 ? (
                    <p className="mt-4 text-sm text-gray-500">No ranking preview available.</p>
                  ) : (
                    <div className="mt-4 space-y-3">
                      {rankingPreviewRows.map((entry) => {
                        const highlighted = entry.studentId === studentId;
                        const scoreLabel =
                          entry.percentValue != null ? `${entry.percentValue}%` : entry.score ?? '-';

                        return (
                          <div
                            key={entry.studentId}
                            className={`flex items-center justify-between rounded-2xl px-4 py-3 ${
                              highlighted ? 'bg-amber-100' : 'bg-white'
                            }`}
                          >
                            <div>
                              <p className="text-sm font-semibold text-gray-900">
                                #{entry.rank} {entry.studentFirstName} {entry.studentLastName}
                              </p>
                              {entry.teacherComment ? (
                                <p className="mt-1 text-xs text-gray-500">{entry.teacherComment}</p>
                              ) : null}
                            </div>
                            <p className="text-sm font-semibold text-gray-900">{scoreLabel}</p>
                          </div>
                        );
                      })}
                    </div>
                  )}
                </div>
              </div>
            ) : null}
          </section>
        </div>
      ) : null}
    </div>
  );
}
