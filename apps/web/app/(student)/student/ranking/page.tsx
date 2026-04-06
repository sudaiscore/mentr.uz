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

type RankingBoard = {
  test: StudentTestItem;
  ranking: TestRankingItem[];
  error?: string;
};

function SummaryCard({
  label,
  value,
  helper,
}: {
  label: string;
  value: string;
  helper: string;
}) {
  return (
    <div className="rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
      <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
        {label}
      </p>
      <p className="mt-3 text-2xl font-semibold text-gray-900">{value}</p>
      <p className="mt-2 text-xs text-gray-500">{helper}</p>
    </div>
  );
}

export default function StudentRankingPage() {
  const { user } = useAuth();
  const studentId = getStudentProfileId(user);

  const [boards, setBoards] = useState<RankingBoard[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [partialData, setPartialData] = useState(false);

  useEffect(() => {
    let cancelled = false;

    async function loadRankingBoards() {
      if (!studentId) {
        setLoading(false);
        setError('Your student profile is not linked yet.');
        return;
      }

      setLoading(true);
      setError('');
      setPartialData(false);

      try {
        const testsResult = await loadStudentTests(studentId, 5);
        const rankingResults = await Promise.allSettled(
          testsResult.items.map((item) => getTestRanking(item.id)),
        );

        if (cancelled) return;

        const nextBoards = testsResult.items.map((item, index) => {
          const ranking = rankingResults[index];

          if (ranking?.status === 'fulfilled') {
            return {
              test: item,
              ranking: ranking.value,
            };
          }

          const message =
            ranking?.reason instanceof ApiError
              ? ranking.reason.message
              : 'Ranking is unavailable for this test.';

          return {
            test: item,
            ranking: [],
            error: message,
          };
        });

        setBoards(nextBoards);
        setPartialData(
          testsResult.partialData ||
            rankingResults.some((result) => result.status === 'rejected'),
        );
      } catch (err) {
        if (!cancelled) {
          setBoards([]);
          setPartialData(false);
          setError(
            err instanceof ApiError
              ? err.message
              : 'Could not load ranking data right now.',
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadRankingBoards().catch(() => undefined);

    return () => {
      cancelled = true;
    };
  }, [studentId]);

  const rankedEntries = useMemo(
    () =>
      boards
        .map((board) => board.ranking.find((entry) => entry.studentId === studentId) ?? null)
        .filter((entry): entry is TestRankingItem => entry != null),
    [boards, studentId],
  );

  const bestRank =
    rankedEntries.length > 0
      ? Math.min(...rankedEntries.map((entry) => entry.rank))
      : null;
  const latestScore = rankedEntries[0]
    ? rankedEntries[0].percentValue != null
      ? `${rankedEntries[0].percentValue}%`
      : rankedEntries[0].score != null
        ? `${rankedEntries[0].score}`
        : '-'
    : null;

  if (loading) {
    return (
      <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center text-sm text-gray-400 shadow-sm">
        Loading ranking...
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-2xl font-semibold text-gray-900">Ranking</h2>
          <p className="mt-1 text-sm text-gray-500">
            Recent ranking boards based on available test ranking endpoints.
          </p>
        </div>
        {partialData ? (
          <p className="text-sm text-amber-600">
            Some ranking data could not be fully resolved.
          </p>
        ) : null}
      </div>

      {error ? (
        <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      {!error ? (
        <div className="grid gap-4 md:grid-cols-3">
          <SummaryCard
            label="Ranked Tests"
            value={String(rankedEntries.length)}
            helper="Tests where your ranking is currently visible"
          />
          <SummaryCard
            label="Best Rank"
            value={bestRank != null ? `#${bestRank}` : '-'}
            helper="Best position across recent ranking boards"
          />
          <SummaryCard
            label="Latest Score"
            value={latestScore ?? '-'}
            helper="Most recent visible ranked score"
          />
        </div>
      ) : null}

      {!error && boards.length === 0 ? (
        <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center shadow-sm">
          <h3 className="text-lg font-semibold text-gray-900">No ranking data yet</h3>
          <p className="mt-2 text-sm text-gray-500">
            Ranking will appear here when your tests include ranking information.
          </p>
        </div>
      ) : !error ? (
        <div className="space-y-4">
          {boards.map((board) => {
            const currentStudentEntry =
              board.ranking.find((entry) => entry.studentId === studentId) ?? null;
            const topRows =
              currentStudentEntry &&
              !board.ranking.slice(0, 5).some((entry) => entry.studentId === studentId)
                ? [...board.ranking.slice(0, 5), currentStudentEntry]
                : board.ranking.slice(0, 5);

            return (
              <section
                key={board.test.id}
                className="rounded-3xl border border-gray-100 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-amber-600">
                      Ranking Board
                    </p>
                    <h3 className="mt-1 text-xl font-semibold text-gray-900">
                      {board.test.title}
                    </h3>
                    <p className="mt-1 text-sm text-gray-500">
                      {formatShortDate(board.test.testDate)}
                      {board.test.groupName ? ` · ${board.test.groupName}` : ''}
                    </p>
                  </div>
                  <div className="rounded-2xl bg-amber-50 px-4 py-3 text-right">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-amber-600">
                      Your Position
                    </p>
                    <p className="mt-2 text-lg font-semibold text-amber-900">
                      {currentStudentEntry ? `#${currentStudentEntry.rank}` : board.test.rankLabel ?? '-'}
                    </p>
                    <p className="text-xs text-amber-700">{board.test.scoreLabel}</p>
                  </div>
                </div>

                {board.error ? (
                  <div className="mt-4 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-700">
                    {board.error}
                  </div>
                ) : topRows.length === 0 ? (
                  <p className="mt-4 text-sm text-gray-500">No ranking rows available.</p>
                ) : (
                  <div className="mt-4 space-y-3">
                    {topRows.map((entry) => {
                      const highlighted = entry.studentId === studentId;
                      const scoreLabel =
                        entry.percentValue != null ? `${entry.percentValue}%` : entry.score ?? '-';

                      return (
                        <div
                          key={entry.studentId}
                          className={`flex items-center justify-between rounded-2xl px-4 py-3 ${
                            highlighted ? 'bg-amber-100' : 'bg-gray-50'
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
              </section>
            );
          })}
        </div>
      ) : null}
    </div>
  );
}
