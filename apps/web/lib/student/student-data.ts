import {
  getHomework,
  listHomework,
  type HomeworkStatus,
  type HomeworkSubmission,
} from '@/lib/api/homework';
import {
  getTest,
  listTests,
  type TestResult,
} from '@/lib/api/tests';
import {
  formatTestScoreLabel,
  getTimeValue,
} from './student-utils';

export interface StudentHomeworkItem {
  id: string;
  title: string;
  assignedDate: string;
  groupName: string | null;
  description: string | null;
  attachmentFileIds: string[];
  status: HomeworkStatus;
  score: number | null;
  teacherComment: string | null;
  submittedAt: string | null;
  reviewedAt: string | null;
  submissionFileIds: string[];
  detailAvailable: boolean;
}

export interface StudentHomeworkCollection {
  items: StudentHomeworkItem[];
  total: number;
  partialData: boolean;
}

export interface StudentTestItem {
  id: string;
  title: string;
  testDate: string;
  groupName: string | null;
  mode: 'ONLINE' | 'OFFLINE';
  gradingType: 'SCORE' | 'PERCENT';
  maxScore: number;
  notes: string | null;
  score: number | null;
  percentValue: number | null;
  scoreLabel: string;
  rankNumber: number | null;
  rankLabel: string | null;
  teacherComment: string | null;
  detailAvailable: boolean;
}

export interface StudentTestCollection {
  items: StudentTestItem[];
  total: number;
  partialData: boolean;
}

function pickStudentSubmission(
  submissions: HomeworkSubmission[],
  studentId: string,
): HomeworkSubmission | null {
  return submissions.find((submission) => submission.studentId === studentId) ?? null;
}

function pickStudentResult(
  results: TestResult[],
  studentId: string,
): TestResult | null {
  return results.find((result) => result.studentId === studentId) ?? null;
}

export async function loadStudentHomework(
  studentId: string,
  size = 20,
): Promise<StudentHomeworkCollection> {
  const page = await listHomework({ studentId, page: 0, size });
  const sortedItems = [...page.content].sort(
    (a, b) =>
      getTimeValue(b.assignedDate || b.createdAt) - getTimeValue(a.assignedDate || a.createdAt),
  );
  const detailResults = await Promise.allSettled(
    sortedItems.map((item) => getHomework(item.id)),
  );

  const items: StudentHomeworkItem[] = sortedItems.map((item, index) => {
    const detail = detailResults[index];

    if (!detail || detail.status !== 'fulfilled') {
      return {
        id: item.id,
        title: item.title,
        assignedDate: item.assignedDate,
        groupName: item.groupName,
        description: null,
        attachmentFileIds: [],
        status: 'ASSIGNED',
        score: null,
        teacherComment: null,
        submittedAt: null,
        reviewedAt: null,
        submissionFileIds: [],
        detailAvailable: false,
      };
    }

    const studentSubmission = pickStudentSubmission(detail.value.submissions, studentId);

    return {
      id: item.id,
      title: item.title,
      assignedDate: item.assignedDate,
      groupName: item.groupName,
      description: detail.value.description,
      attachmentFileIds: detail.value.attachmentFileIds,
      status: studentSubmission?.status ?? 'ASSIGNED',
      score: studentSubmission?.score ?? null,
      teacherComment: studentSubmission?.teacherComment ?? null,
      submittedAt: studentSubmission?.submittedAt ?? null,
      reviewedAt: studentSubmission?.reviewedAt ?? null,
      submissionFileIds: studentSubmission?.fileIds ?? [],
      detailAvailable: true,
    };
  });

  return {
    items,
    total: page.totalElements,
    partialData: detailResults.some((result) => result.status === 'rejected'),
  };
}

export async function loadStudentTests(
  studentId: string,
  size = 20,
): Promise<StudentTestCollection> {
  const page = await listTests({ studentId, page: 0, size });
  const sortedItems = [...page.content].sort(
    (a, b) => getTimeValue(b.testDate) - getTimeValue(a.testDate),
  );
  const detailResults = await Promise.allSettled(
    sortedItems.map((item) => getTest(item.id)),
  );

  const items: StudentTestItem[] = sortedItems.map((item, index) => {
    const detail = detailResults[index];

    if (!detail || detail.status !== 'fulfilled') {
      return {
        id: item.id,
        title: item.title,
        testDate: item.testDate,
        groupName: item.groupName,
        mode: item.mode,
        gradingType: item.gradingType,
        maxScore: item.maxScore,
        notes: null,
        score: null,
        percentValue: null,
        scoreLabel: 'Pending',
        rankNumber: null,
        rankLabel: null,
        teacherComment: null,
        detailAvailable: false,
      };
    }

    const studentResult = pickStudentResult(detail.value.results, studentId);

    return {
      id: item.id,
      title: item.title,
      testDate: item.testDate,
      groupName: item.groupName,
      mode: item.mode,
      gradingType: item.gradingType,
      maxScore: item.maxScore,
      notes: detail.value.notes,
      score: studentResult?.score ?? null,
      percentValue: studentResult?.percentValue ?? null,
      scoreLabel: studentResult ? formatTestScoreLabel(studentResult) : 'Pending',
      rankNumber: studentResult?.rankInGroup ?? null,
      rankLabel:
        studentResult?.rankInGroup != null ? `#${studentResult.rankInGroup}` : null,
      teacherComment: studentResult?.teacherComment ?? null,
      detailAvailable: true,
    };
  });

  return {
    items,
    total: page.totalElements,
    partialData: detailResults.some((result) => result.status === 'rejected'),
  };
}
