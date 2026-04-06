'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import { usePathname, useRouter, useSearchParams } from 'next/navigation';
import {
  createDirectParentConversation,
  createDirectStudentConversation,
  createGroupConversation,
  getConversation,
  getMessages,
  listConversations,
  sendBroadcast,
  sendMessage,
  type BroadcastPayload,
  type BroadcastTargetType,
  type ConversationDetail,
  type ConversationSummary,
  type ConversationType,
  type MessageItem,
  type MessagePageResponse,
} from '@/lib/api/messages';
import { listGroups, type GroupListItem } from '@/lib/api/groups';
import { listStudents, type StudentListItem } from '@/lib/api/students';
import { ApiError } from '@/lib/api/client';
import { useAuth } from '@/lib/auth/use-auth';
import { formatDateTime } from '@/lib/student/student-utils';

type MessagingRole = 'teacher' | 'parent' | 'student';
type TeacherActionMode =
  | 'direct-parent'
  | 'direct-student'
  | 'group-chat'
  | 'broadcast'
  | null;

interface MessagingWorkspaceProps {
  role: MessagingRole;
}

const CONVERSATION_TYPE_LABELS: Record<ConversationType, string> = {
  DIRECT_TEACHER_PARENT: 'Direct parent',
  DIRECT_TEACHER_STUDENT: 'Direct student',
  GROUP_CHAT: 'Group chat',
  BROADCAST: 'Broadcast',
};

const ROLE_LABELS: Record<string, string> = {
  TEACHER: 'Teacher',
  PARENT: 'Parent',
  STUDENT: 'Student',
};

const THEMES: Record<
  MessagingRole,
  {
    badge: string;
    border: string;
    button: string;
    buttonSoft: string;
    panel: string;
  }
> = {
  teacher: {
    badge: 'bg-indigo-50 text-indigo-700',
    border: 'border-indigo-100',
    button: 'bg-indigo-600 text-white hover:bg-indigo-700',
    buttonSoft: 'border-indigo-200 text-indigo-700 hover:bg-indigo-50',
    panel: 'bg-indigo-50/70',
  },
  parent: {
    badge: 'bg-emerald-50 text-emerald-700',
    border: 'border-emerald-100',
    button: 'bg-emerald-600 text-white hover:bg-emerald-700',
    buttonSoft: 'border-emerald-200 text-emerald-700 hover:bg-emerald-50',
    panel: 'bg-emerald-50/70',
  },
  student: {
    badge: 'bg-amber-50 text-amber-700',
    border: 'border-amber-100',
    button: 'bg-amber-500 text-white hover:bg-amber-600',
    buttonSoft: 'border-amber-200 text-amber-700 hover:bg-amber-50',
    panel: 'bg-amber-50/70',
  },
};

function getComposerAccess(
  role: MessagingRole,
  conversation: ConversationDetail | null,
): { disabled: boolean; reason: string } {
  if (!conversation) {
    return { disabled: true, reason: 'Select a conversation to start messaging.' };
  }

  if (role === 'teacher') {
    return { disabled: false, reason: '' };
  }

  if (role === 'parent') {
    if (conversation.type === 'DIRECT_TEACHER_PARENT') {
      return { disabled: false, reason: '' };
    }
    return {
      disabled: true,
      reason: 'Parents can only reply in direct teacher conversations in this MVP.',
    };
  }

  if (conversation.type === 'DIRECT_TEACHER_STUDENT') {
    return { disabled: false, reason: '' };
  }

  if (conversation.type === 'GROUP_CHAT') {
    return {
      disabled: true,
      reason: 'Group chat is read-only for students in this MVP.',
    };
  }

  return {
    disabled: true,
    reason: 'Sending is not available in this conversation.',
  };
}

function getDisplayMessages(page: MessagePageResponse | null): MessageItem[] {
  if (!page) return [];
  return page.order === 'DESC' ? [...page.content].reverse() : page.content;
}

function getConversationTitle(conversation: ConversationSummary | ConversationDetail): string {
  return conversation.title || conversation.groupName || 'Conversation';
}

function getConversationSubtitle(conversation: ConversationSummary | ConversationDetail): string {
  if (conversation.type === 'GROUP_CHAT' && conversation.groupName) {
    return `Group • ${conversation.groupName}`;
  }
  return CONVERSATION_TYPE_LABELS[conversation.type];
}

function EmptyState({
  title,
  description,
}: {
  title: string;
  description: string;
}) {
  return (
    <div className="flex min-h-[240px] flex-col items-center justify-center px-6 py-12 text-center">
      <p className="mb-2 text-lg font-semibold text-gray-900">{title}</p>
      <p className="max-w-md text-sm text-gray-500">{description}</p>
    </div>
  );
}

function TeacherActions({
  groups,
  groupsLoading,
  students,
  studentsLoading,
  mode,
  onModeChange,
  onConversationReady,
  onRefresh,
}: {
  groups: GroupListItem[];
  groupsLoading: boolean;
  students: StudentListItem[];
  studentsLoading: boolean;
  mode: TeacherActionMode;
  onModeChange: (mode: TeacherActionMode) => void;
  onConversationReady: (conversationId: string) => void;
  onRefresh: () => Promise<void>;
}) {
  const [parentId, setParentId] = useState('');
  const [studentId, setStudentId] = useState('');
  const [groupId, setGroupId] = useState('');
  const [broadcastTargetType, setBroadcastTargetType] =
    useState<BroadcastTargetType>('all_parents');
  const [broadcastGroupId, setBroadcastGroupId] = useState('');
  const [selectedStudentIds, setSelectedStudentIds] = useState<string[]>([]);
  const [broadcastBody, setBroadcastBody] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  function toggleStudent(student: StudentListItem) {
    setSelectedStudentIds((current) =>
      current.includes(student.id)
        ? current.filter((id) => id !== student.id)
        : [...current, student.id],
    );
  }

  async function handleDirectParentSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!parentId.trim()) {
      setError('Parent profile ID is required.');
      return;
    }
    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      const conversation = await createDirectParentConversation(parentId.trim());
      await onRefresh();
      onConversationReady(conversation.id);
      setSuccess('Direct parent conversation is ready.');
      setParentId('');
      onModeChange(null);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not open parent conversation.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDirectStudentSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!studentId) {
      setError('Select a student first.');
      return;
    }
    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      const conversation = await createDirectStudentConversation(studentId);
      await onRefresh();
      onConversationReady(conversation.id);
      setSuccess('Direct student conversation is ready.');
      setStudentId('');
      onModeChange(null);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not open student conversation.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleGroupSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!groupId) {
      setError('Select a group first.');
      return;
    }
    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      const conversation = await createGroupConversation(groupId);
      await onRefresh();
      onConversationReady(conversation.id);
      setSuccess('Group conversation is ready.');
      setGroupId('');
      onModeChange(null);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not open group conversation.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleBroadcastSubmit(event: React.FormEvent) {
    event.preventDefault();
    const trimmedBody = broadcastBody.trim();
    if (!trimmedBody) {
      setError('Broadcast body is required.');
      return;
    }
    if (broadcastTargetType === 'group_parents' && !broadcastGroupId) {
      setError('Choose a group for group parent broadcast.');
      return;
    }
    if (broadcastTargetType === 'selected_students' && selectedStudentIds.length === 0) {
      setError('Select at least one student.');
      return;
    }

    const payload: BroadcastPayload = {
      targetType: broadcastTargetType,
      body: trimmedBody,
      attachmentFileIds: [],
      ...(broadcastTargetType === 'group_parents' ? { groupId: broadcastGroupId } : {}),
      ...(broadcastTargetType === 'selected_students'
        ? { studentIds: selectedStudentIds }
        : {}),
    };

    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      const result = await sendBroadcast(payload);
      await onRefresh();
      onConversationReady(result.conversationId);
      setSuccess(`Broadcast sent to ${result.recipientCount} recipient(s).`);
      setBroadcastBody('');
      setBroadcastGroupId('');
      setSelectedStudentIds([]);
      onModeChange(null);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not send broadcast.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="mb-4 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-sm font-semibold text-gray-900">Teacher Actions</h2>
          <p className="text-xs text-gray-500">
            Start direct chats, open group rooms, or send a simple broadcast.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            onClick={() => onModeChange(mode === 'direct-parent' ? null : 'direct-parent')}
            className="btn-outline px-3 py-2 text-xs"
            type="button"
          >
            Direct parent
          </button>
          <button
            onClick={() => onModeChange(mode === 'direct-student' ? null : 'direct-student')}
            className="btn-outline px-3 py-2 text-xs"
            type="button"
          >
            Direct student
          </button>
          <button
            onClick={() => onModeChange(mode === 'group-chat' ? null : 'group-chat')}
            className="btn-outline px-3 py-2 text-xs"
            type="button"
          >
            Group chat
          </button>
          <button
            onClick={() => onModeChange(mode === 'broadcast' ? null : 'broadcast')}
            className="btn-primary px-3 py-2 text-xs"
            type="button"
          >
            Broadcast
          </button>
        </div>
      </div>

      {error ? (
        <div className="mt-3 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      {success ? (
        <div className="mt-3 rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-700">
          {success}
        </div>
      ) : null}

      {mode === 'direct-parent' ? (
        <form onSubmit={handleDirectParentSubmit} className="mt-4 grid gap-3 md:grid-cols-[1fr_auto]">
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">
              Parent profile ID
            </label>
            <input
              value={parentId}
              onChange={(event) => setParentId(event.target.value)}
              className="input-base w-full"
              placeholder="Paste parent profile UUID"
              disabled={submitting}
            />
            <p className="mt-1 text-xs text-gray-400">
              Teacher-safe parent listing is not exposed yet, so this MVP uses a manual ID fallback.
            </p>
          </div>
          <button
            type="submit"
            disabled={submitting}
            className="btn-primary self-end px-4 py-2 text-sm disabled:opacity-60"
          >
            {submitting ? 'Opening…' : 'Open chat'}
          </button>
        </form>
      ) : null}

      {mode === 'direct-student' ? (
        <form onSubmit={handleDirectStudentSubmit} className="mt-4 grid gap-3 md:grid-cols-[1fr_auto]">
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Student</label>
            <select
              value={studentId}
              onChange={(event) => setStudentId(event.target.value)}
              className="input-base w-full"
              disabled={submitting || studentsLoading}
            >
              <option value="">Select a student</option>
              {students.map((student) => (
                <option key={student.id} value={student.id}>
                  {student.fullName}
                </option>
              ))}
            </select>
            <p className="mt-1 text-xs text-gray-400">
              Only students with linked platform accounts can open direct conversations.
            </p>
          </div>
          <button
            type="submit"
            disabled={submitting || studentsLoading}
            className="btn-primary self-end px-4 py-2 text-sm disabled:opacity-60"
          >
            {submitting ? 'Opening…' : 'Open chat'}
          </button>
        </form>
      ) : null}

      {mode === 'group-chat' ? (
        <form onSubmit={handleGroupSubmit} className="mt-4 grid gap-3 md:grid-cols-[1fr_auto]">
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Group</label>
            <select
              value={groupId}
              onChange={(event) => setGroupId(event.target.value)}
              className="input-base w-full"
              disabled={submitting || groupsLoading}
            >
              <option value="">Select a group</option>
              {groups.map((group) => (
                <option key={group.id} value={group.id}>
                  {group.name}
                </option>
              ))}
            </select>
          </div>
          <button
            type="submit"
            disabled={submitting || groupsLoading}
            className="btn-primary self-end px-4 py-2 text-sm disabled:opacity-60"
          >
            {submitting ? 'Opening…' : 'Open group'}
          </button>
        </form>
      ) : null}

      {mode === 'broadcast' ? (
        <form onSubmit={handleBroadcastSubmit} className="mt-4 space-y-4">
          <div className="grid gap-3 md:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Audience</label>
              <select
                value={broadcastTargetType}
                onChange={(event) =>
                  setBroadcastTargetType(event.target.value as BroadcastTargetType)
                }
                className="input-base w-full"
                disabled={submitting}
              >
                <option value="all_parents">All parents</option>
                <option value="group_parents">Parents of one group</option>
                <option value="selected_students">Selected students</option>
              </select>
            </div>

            {broadcastTargetType === 'group_parents' ? (
              <div>
                <label className="mb-1 block text-xs font-medium text-gray-600">Group</label>
                <select
                  value={broadcastGroupId}
                  onChange={(event) => setBroadcastGroupId(event.target.value)}
                  className="input-base w-full"
                  disabled={submitting || groupsLoading}
                >
                  <option value="">Select a group</option>
                  {groups.map((group) => (
                    <option key={group.id} value={group.id}>
                      {group.name}
                    </option>
                  ))}
                </select>
              </div>
            ) : null}
          </div>

          {broadcastTargetType === 'selected_students' ? (
            <div>
              <label className="mb-2 block text-xs font-medium text-gray-600">
                Students
              </label>
              <div className="max-h-44 space-y-2 overflow-y-auto rounded-xl border border-gray-200 bg-gray-50 p-3">
                {students.length === 0 ? (
                  <p className="text-sm text-gray-500">
                    {studentsLoading ? 'Loading students…' : 'No students available.'}
                  </p>
                ) : (
                  students.map((student) => {
                    const checked = selectedStudentIds.includes(student.id);
                    return (
                      <label
                        key={student.id}
                        className="flex items-center justify-between gap-3 rounded-lg bg-white px-3 py-2 text-sm text-gray-700"
                      >
                        <span>{student.fullName}</span>
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() => toggleStudent(student)}
                          disabled={submitting}
                        />
                      </label>
                    );
                  })
                )}
              </div>
            </div>
          ) : null}

          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Message</label>
            <textarea
              value={broadcastBody}
              onChange={(event) => setBroadcastBody(event.target.value)}
              rows={4}
              className="input-base w-full resize-none"
              placeholder="Tomorrow no lesson"
              disabled={submitting}
            />
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={submitting}
              className="btn-primary px-4 py-2 text-sm disabled:opacity-60"
            >
              {submitting ? 'Sending…' : 'Send broadcast'}
            </button>
          </div>
        </form>
      ) : null}
    </div>
  );
}

export function MessagingWorkspace({ role }: MessagingWorkspaceProps) {
  const { user } = useAuth();
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const theme = THEMES[role];
  const selectedConversationId = searchParams.get('conversationId');

  const [conversations, setConversations] = useState<ConversationSummary[]>([]);
  const [conversationsLoading, setConversationsLoading] = useState(true);
  const [conversationsError, setConversationsError] = useState('');

  const [conversation, setConversation] = useState<ConversationDetail | null>(null);
  const [conversationLoading, setConversationLoading] = useState(false);
  const [conversationError, setConversationError] = useState('');

  const [messagePage, setMessagePage] = useState<MessagePageResponse | null>(null);
  const [messagesLoading, setMessagesLoading] = useState(false);
  const [messagesError, setMessagesError] = useState('');

  const [draft, setDraft] = useState('');
  const [sendError, setSendError] = useState('');
  const [sending, setSending] = useState(false);

  const [teacherMode, setTeacherMode] = useState<TeacherActionMode>(null);
  const [teacherStudents, setTeacherStudents] = useState<StudentListItem[]>([]);
  const [teacherGroups, setTeacherGroups] = useState<GroupListItem[]>([]);
  const [teacherStudentsLoading, setTeacherStudentsLoading] = useState(false);
  const [teacherGroupsLoading, setTeacherGroupsLoading] = useState(false);

  const messagesContainerRef = useRef<HTMLDivElement>(null);

  const selectedSummary = useMemo(
    () => conversations.find((item) => item.id === selectedConversationId) ?? null,
    [conversations, selectedConversationId],
  );

  const displayedMessages = useMemo(
    () => getDisplayMessages(messagePage),
    [messagePage],
  );

  const composerAccess = useMemo(
    () => getComposerAccess(role, conversation),
    [conversation, role],
  );

  function setConversationQuery(conversationId: string | null) {
    const params = new URLSearchParams(searchParams.toString());
    if (conversationId) {
      params.set('conversationId', conversationId);
    } else {
      params.delete('conversationId');
    }

    const query = params.toString();
    router.replace(query ? `${pathname}?${query}` : pathname, { scroll: false });
  }

  async function loadConversations() {
    setConversationsLoading(true);
    setConversationsError('');
    try {
      const response = await listConversations({ page: 0, size: 50 });
      setConversations(response.content);
      if (
        selectedConversationId &&
        !response.content.some((item) => item.id === selectedConversationId)
      ) {
        setConversation(null);
        setMessagePage(null);
        setConversationQuery(null);
      }
    } catch (err) {
      setConversationsError(
        err instanceof ApiError ? err.message : 'Could not load conversations.',
      );
    } finally {
      setConversationsLoading(false);
    }
  }

  async function loadSelectedConversation(conversationId: string) {
    setConversationLoading(true);
    setMessagesLoading(true);
    setConversationError('');
    setMessagesError('');

    try {
      const [conversationData, messageData] = await Promise.all([
        getConversation(conversationId),
        getMessages(conversationId, { page: 0, size: 100 }),
      ]);
      setConversation(conversationData);
      setMessagePage(messageData);
    } catch (err) {
      const message =
        err instanceof ApiError ? err.message : 'Could not load the conversation.';
      setConversationError(message);
      setMessagesError(message);
      setConversation(null);
      setMessagePage(null);
      if (err instanceof ApiError && err.status === 404) {
        setConversationQuery(null);
      }
    } finally {
      setConversationLoading(false);
      setMessagesLoading(false);
    }
  }

  async function loadTeacherTargets() {
    if (role !== 'teacher') return;

    setTeacherStudentsLoading(true);
    setTeacherGroupsLoading(true);
    try {
      const [studentResponse, groupResponse] = await Promise.all([
        listStudents({ page: 0, size: 100 }),
        listGroups({ page: 0, size: 100 }),
      ]);
      setTeacherStudents(studentResponse.content);
      setTeacherGroups(groupResponse.content);
    } catch {
      setTeacherStudents([]);
      setTeacherGroups([]);
    } finally {
      setTeacherStudentsLoading(false);
      setTeacherGroupsLoading(false);
    }
  }

  async function handleRefresh() {
    await loadConversations();
    if (selectedConversationId) {
      await loadSelectedConversation(selectedConversationId);
    }
  }

  async function handleSendMessage(event: React.FormEvent) {
    event.preventDefault();
    if (!conversation || composerAccess.disabled) return;

    const body = draft.trim();
    if (!body) {
      setSendError('Write a message before sending.');
      return;
    }

    setSending(true);
    setSendError('');
    try {
      await sendMessage(conversation.id, {
        body,
        messageType: 'TEXT',
        attachmentFileIds: [],
      });
      setDraft('');
      await Promise.all([loadConversations(), loadSelectedConversation(conversation.id)]);
    } catch (err) {
      setSendError(err instanceof ApiError ? err.message : 'Could not send message.');
    } finally {
      setSending(false);
    }
  }

  useEffect(() => {
    void loadConversations();
    void loadTeacherTargets();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [role]);

  useEffect(() => {
    if (!selectedConversationId) {
      setConversation(null);
      setMessagePage(null);
      setConversationError('');
      setMessagesError('');
      return;
    }

    void loadSelectedConversation(selectedConversationId);
  }, [selectedConversationId]);

  useEffect(() => {
    if (!messagesContainerRef.current) return;
    messagesContainerRef.current.scrollTop = messagesContainerRef.current.scrollHeight;
  }, [displayedMessages.length]);

  const headingText =
    role === 'teacher'
      ? 'Keep conversations with families and learners in one place.'
      : role === 'parent'
        ? 'Read updates from your teacher and reply in direct messages.'
        : 'Read teacher updates, open direct chats, and follow group messages.';

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Messages</h1>
          <p className="text-sm text-gray-500">{headingText}</p>
        </div>
        <button
          onClick={() => void handleRefresh()}
          className={`inline-flex items-center justify-center rounded-xl border px-4 py-2 text-sm font-medium transition-colors ${theme.buttonSoft}`}
          type="button"
        >
          Refresh
        </button>
      </div>

      {role === 'teacher' ? (
        <TeacherActions
          groups={teacherGroups}
          groupsLoading={teacherGroupsLoading}
          students={teacherStudents}
          studentsLoading={teacherStudentsLoading}
          mode={teacherMode}
          onModeChange={setTeacherMode}
          onConversationReady={setConversationQuery}
          onRefresh={loadConversations}
        />
      ) : null}

      <div className="grid gap-4 md:grid-cols-[320px,minmax(0,1fr)]">
        <section
          className={`${selectedConversationId ? 'hidden md:flex' : 'flex'} min-h-[540px] flex-col rounded-3xl border bg-white shadow-sm ${theme.border}`}
        >
          <div className={`border-b p-4 ${theme.border}`}>
            <p className="text-sm font-semibold text-gray-900">Conversations</p>
            <p className="mt-1 text-xs text-gray-500">
              {conversationsLoading
                ? 'Refreshing your inbox…'
                : `${conversations.length} conversation${conversations.length === 1 ? '' : 's'}`}
            </p>
          </div>

          {conversationsError ? (
            <div className="m-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {conversationsError}
            </div>
          ) : null}

          <div className="flex-1 overflow-y-auto">
            {conversationsLoading ? (
              <div className="p-6 text-sm text-gray-400">Loading conversations…</div>
            ) : conversations.length === 0 ? (
              <EmptyState
                title="No conversations yet"
                description={
                  role === 'teacher'
                    ? 'Open a direct parent, direct student, group, or broadcast conversation to get started.'
                    : 'Your teacher has not started a conversation here yet.'
                }
              />
            ) : (
              <ul className="divide-y divide-gray-100">
                {conversations.map((item) => {
                  const active = item.id === selectedConversationId;
                  return (
                    <li key={item.id}>
                      <button
                        type="button"
                        onClick={() => setConversationQuery(item.id)}
                        className={`w-full px-4 py-4 text-left transition-colors ${
                          active ? `${theme.panel}` : 'hover:bg-gray-50'
                        }`}
                      >
                        <div className="flex items-start justify-between gap-3">
                          <div className="min-w-0 flex-1">
                            <div className="flex items-center gap-2">
                              <p className="truncate text-sm font-semibold text-gray-900">
                                {getConversationTitle(item)}
                              </p>
                              <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${theme.badge}`}>
                                {getConversationSubtitle(item)}
                              </span>
                            </div>
                            <p className="mt-1 truncate text-xs text-gray-500">
                              {item.lastMessage
                                ? `${item.lastMessage.senderDisplayName}: ${item.lastMessage.bodyPreview ?? 'Attachment'}`
                                : 'No messages yet'}
                            </p>
                          </div>
                          <div className="shrink-0 text-right">
                            <p className="text-[11px] text-gray-400">
                              {formatDateTime(item.updatedAt)}
                            </p>
                            {item.unreadCount > 0 ? (
                              <span className={`mt-2 inline-flex rounded-full px-2 py-0.5 text-[10px] font-semibold ${theme.badge}`}>
                                {item.unreadCount} new
                              </span>
                            ) : null}
                          </div>
                        </div>
                      </button>
                    </li>
                  );
                })}
              </ul>
            )}
          </div>
        </section>

        <section
          className={`${selectedConversationId ? 'flex' : 'hidden md:flex'} min-h-[540px] flex-col rounded-3xl border bg-white shadow-sm ${theme.border}`}
        >
          {!selectedConversationId ? (
            <EmptyState
              title="Pick a conversation"
              description="Choose a conversation from the left panel to read the history and send a message."
            />
          ) : (
            <>
              <div className={`border-b p-4 ${theme.border}`}>
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <button
                      type="button"
                      onClick={() => setConversationQuery(null)}
                      className="mb-3 inline-flex items-center rounded-lg border border-gray-200 px-2.5 py-1 text-xs font-medium text-gray-500 md:hidden"
                    >
                      Back
                    </button>
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="truncate text-lg font-semibold text-gray-900">
                        {conversation
                          ? getConversationTitle(conversation)
                          : selectedSummary
                            ? getConversationTitle(selectedSummary)
                            : 'Conversation'}
                      </h2>
                      <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${theme.badge}`}>
                        {conversation
                          ? getConversationSubtitle(conversation)
                          : selectedSummary
                            ? getConversationSubtitle(selectedSummary)
                            : 'Conversation'}
                      </span>
                    </div>
                    <p className="mt-1 text-xs text-gray-500">
                      {conversation
                        ? conversation.participants
                            .map((participant) => `${participant.displayName} (${ROLE_LABELS[participant.role] ?? participant.role})`)
                            .join(' • ')
                        : 'Loading participants…'}
                    </p>
                  </div>
                  <div className="text-right text-xs text-gray-400">
                    <p>Updated</p>
                    <p>{conversation ? formatDateTime(conversation.updatedAt) : '-'}</p>
                  </div>
                </div>
              </div>

              {conversationError ? (
                <div className="m-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                  {conversationError}
                </div>
              ) : null}

              <div ref={messagesContainerRef} className="flex-1 space-y-3 overflow-y-auto bg-gray-50/80 p-4">
                {conversationLoading || messagesLoading ? (
                  <p className="text-sm text-gray-400">Loading messages…</p>
                ) : messagesError ? (
                  <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                    {messagesError}
                  </div>
                ) : displayedMessages.length === 0 ? (
                  <EmptyState
                    title="No messages yet"
                    description="This conversation is ready, but nobody has sent a message yet."
                  />
                ) : (
                  displayedMessages.map((message) => {
                    const mine = message.senderUserId === user?.id;
                    return (
                      <article
                        key={message.id}
                        className={`flex ${mine ? 'justify-end' : 'justify-start'}`}
                      >
                        <div
                          className={`max-w-[88%] rounded-2xl border px-4 py-3 shadow-sm ${
                            mine
                              ? `${theme.panel} ${theme.border}`
                              : 'border-gray-200 bg-white'
                          }`}
                        >
                          <div className="mb-1 flex flex-wrap items-center gap-2">
                            <p className="text-sm font-semibold text-gray-900">
                              {message.senderDisplayName}
                            </p>
                            <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[10px] font-semibold text-gray-500">
                              {ROLE_LABELS[message.senderRole] ?? message.senderRole}
                            </span>
                            <span className="text-[11px] text-gray-400">
                              {formatDateTime(message.sentAt)}
                            </span>
                          </div>
                          <p className="whitespace-pre-wrap text-sm text-gray-700">
                            {message.deletedAt ? 'Message removed' : message.body || 'Attachment'}
                          </p>
                          {message.attachmentFileIds.length > 0 ? (
                            <p className="mt-2 text-xs text-gray-400">
                              Attachment IDs: {message.attachmentFileIds.join(', ')}
                            </p>
                          ) : null}
                        </div>
                      </article>
                    );
                  })
                )}
              </div>

              <div className={`border-t bg-white p-4 ${theme.border}`}>
                {composerAccess.disabled ? (
                  <div className={`rounded-2xl border px-4 py-3 text-sm ${theme.border} ${theme.panel}`}>
                    <p className="font-medium text-gray-900">Sending disabled</p>
                    <p className="mt-1 text-gray-600">{composerAccess.reason}</p>
                  </div>
                ) : (
                  <form onSubmit={handleSendMessage} className="space-y-3">
                    {sendError ? (
                      <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                        {sendError}
                      </div>
                    ) : null}
                    <textarea
                      value={draft}
                      onChange={(event) => setDraft(event.target.value)}
                      rows={3}
                      className="input-base w-full resize-none"
                      placeholder="Write a message…"
                      disabled={sending}
                    />
                    <div className="flex items-center justify-between gap-3">
                      <p className="text-xs text-gray-400">
                        Attachments are not wired in this MVP composer yet.
                      </p>
                      <button
                        type="submit"
                        disabled={sending}
                        className={`inline-flex items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold transition-colors disabled:opacity-60 ${theme.button}`}
                      >
                        {sending ? 'Sending…' : 'Send message'}
                      </button>
                    </div>
                  </form>
                )}
              </div>
            </>
          )}
        </section>
      </div>
    </div>
  );
}
