'use client';

import { useEffect, useMemo, useState } from 'react';
import {
  listNotificationPreferences,
  listNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  updateNotificationPreferences,
  type NotificationEventType,
  type NotificationItem,
  type NotificationPreference,
} from '@/lib/api/notifications';
import {
  createTelegramConnectToken,
  getTelegramLinkStatus,
  unlinkTelegram,
  type TelegramConnectTokenResponse,
  type TelegramLinkStatus,
} from '@/lib/api/telegram';
import { ApiError } from '@/lib/api/client';
import { formatDateTime } from '@/lib/student/student-utils';

type NotificationRole = 'teacher' | 'parent' | 'student';

interface NotificationWorkspaceProps {
  role: NotificationRole;
}

const EVENT_LABELS: Record<NotificationEventType, string> = {
  lesson_reminder: 'Lesson reminder',
  lesson_cancelled: 'Lesson cancelled',
  homework_assigned: 'Homework assigned',
  test_result_published: 'Test result published',
  attendance_absent: 'Attendance absent',
  attendance_streak_absent: 'Absence streak',
  system: 'System',
};

const EVENT_OPTIONS: NotificationEventType[] = [
  'lesson_reminder',
  'lesson_cancelled',
  'homework_assigned',
  'test_result_published',
  'attendance_absent',
  'attendance_streak_absent',
  'system',
];

const THEMES: Record<
  NotificationRole,
  {
    badge: string;
    button: string;
    buttonSoft: string;
    border: string;
    panel: string;
  }
> = {
  teacher: {
    badge: 'bg-indigo-50 text-indigo-700',
    button: 'bg-indigo-600 text-white hover:bg-indigo-700',
    buttonSoft: 'border-indigo-200 text-indigo-700 hover:bg-indigo-50',
    border: 'border-indigo-100',
    panel: 'bg-indigo-50/70',
  },
  parent: {
    badge: 'bg-emerald-50 text-emerald-700',
    button: 'bg-emerald-600 text-white hover:bg-emerald-700',
    buttonSoft: 'border-emerald-200 text-emerald-700 hover:bg-emerald-50',
    border: 'border-emerald-100',
    panel: 'bg-emerald-50/70',
  },
  student: {
    badge: 'bg-amber-50 text-amber-700',
    button: 'bg-amber-500 text-white hover:bg-amber-600',
    buttonSoft: 'border-amber-200 text-amber-700 hover:bg-amber-50',
    border: 'border-amber-100',
    panel: 'bg-amber-50/70',
  },
};

function EmptyState({ title, description }: { title: string; description: string }) {
  return (
    <div className="flex min-h-[220px] flex-col items-center justify-center px-6 py-12 text-center">
      <p className="mb-2 text-lg font-semibold text-gray-900">{title}</p>
      <p className="max-w-md text-sm text-gray-500">{description}</p>
    </div>
  );
}

function PreferencesPanel({
  preferences,
  loading,
  saving,
  error,
  saveError,
  theme,
  onToggle,
  onSave,
}: {
  preferences: NotificationPreference[];
  loading: boolean;
  saving: boolean;
  error: string;
  saveError: string;
  theme: (typeof THEMES)[NotificationRole];
  onToggle: (
    id: string,
    field: 'enabled' | 'viaInApp' | 'viaTelegram',
    value: boolean,
  ) => void;
  onSave: () => Promise<void>;
}) {
  return (
    <section className={`rounded-3xl border bg-white shadow-sm ${theme.border}`}>
      <div className={`border-b p-5 ${theme.border}`}>
        <h2 className="text-lg font-semibold text-gray-900">Notification preferences</h2>
        <p className="mt-1 text-sm text-gray-500">
          In-app delivery stays on-platform, and Telegram can be layered on where you enable it.
        </p>
      </div>

      {error ? (
        <div className="m-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      {saveError ? (
        <div className="mx-4 mt-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {saveError}
        </div>
      ) : null}

      <div className="p-4">
        {loading ? (
          <p className="text-sm text-gray-400">Loading preferences...</p>
        ) : preferences.length === 0 ? (
          <EmptyState
            title="No preferences yet"
            description="Teacher notification preferences will appear here once they are loaded from the backend."
          />
        ) : (
          <div className="space-y-3">
            {preferences.map((preference) => (
              <article
                key={preference.id}
                className="rounded-2xl border border-gray-100 bg-gray-50/80 p-4"
              >
                <div className="flex flex-wrap items-center gap-2">
                  <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${theme.badge}`}>
                    {preference.targetRole}
                  </span>
                  <p className="text-sm font-semibold text-gray-900">
                    {EVENT_LABELS[preference.eventType]}
                  </p>
                </div>
                <div className="mt-3 grid gap-3 sm:grid-cols-3">
                  <label className="flex items-center justify-between gap-3 rounded-xl bg-white px-3 py-2 text-sm text-gray-700">
                    <span>Enabled</span>
                    <input
                      type="checkbox"
                      checked={preference.enabled}
                      onChange={(event) =>
                        onToggle(preference.id, 'enabled', event.target.checked)
                      }
                    />
                  </label>
                  <label className="flex items-center justify-between gap-3 rounded-xl bg-white px-3 py-2 text-sm text-gray-700">
                    <span>In-app</span>
                    <input
                      type="checkbox"
                      checked={preference.viaInApp}
                      onChange={(event) =>
                        onToggle(preference.id, 'viaInApp', event.target.checked)
                      }
                    />
                  </label>
                  <label className="flex items-center justify-between gap-3 rounded-xl bg-white px-3 py-2 text-sm text-gray-700">
                    <span>Telegram</span>
                    <input
                      type="checkbox"
                      checked={preference.viaTelegram}
                      onChange={(event) =>
                        onToggle(preference.id, 'viaTelegram', event.target.checked)
                      }
                    />
                  </label>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>

      <div className={`border-t p-4 ${theme.border}`}>
        <button
          type="button"
          onClick={() => void onSave()}
          disabled={loading || saving || preferences.length === 0}
          className={`inline-flex items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold transition-colors disabled:opacity-60 ${theme.button}`}
        >
          {saving ? 'Saving...' : 'Save preferences'}
        </button>
      </div>
    </section>
  );
}

function TelegramPanel({
  role,
  status,
  connectToken,
  loading,
  actionLoading,
  error,
  actionError,
  theme,
  onRefresh,
  onConnect,
  onUnlink,
}: {
  role: NotificationRole;
  status: TelegramLinkStatus | null;
  connectToken: TelegramConnectTokenResponse | null;
  loading: boolean;
  actionLoading: boolean;
  error: string;
  actionError: string;
  theme: (typeof THEMES)[NotificationRole];
  onRefresh: () => Promise<void>;
  onConnect: () => Promise<void>;
  onUnlink: () => Promise<void>;
}) {
  const linked = !!status?.linked;
  const heading =
    role === 'teacher'
      ? 'Link your Telegram account so supported notifications can also reach you there later.'
      : role === 'parent'
        ? 'Link Telegram to receive supported school alerts outside the app when enabled by the teacher.'
        : 'Link Telegram to receive supported academic alerts outside the app when enabled by the teacher.';

  return (
    <section className={`rounded-3xl border bg-white shadow-sm ${theme.border}`}>
      <div className={`border-b p-5 ${theme.border}`}>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-semibold text-gray-900">Telegram</h2>
            <p className="mt-1 text-sm text-gray-500">{heading}</p>
          </div>
          <span
            className={`rounded-full px-3 py-1 text-xs font-semibold ${
              linked ? 'bg-green-50 text-green-700' : 'bg-gray-100 text-gray-600'
            }`}
          >
            {linked ? 'Linked' : 'Not linked'}
          </span>
        </div>
      </div>

      {error ? (
        <div className="m-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      {actionError ? (
        <div className="mx-4 mt-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {actionError}
        </div>
      ) : null}

      <div className="space-y-4 p-4">
        {loading ? (
          <p className="text-sm text-gray-400">Loading Telegram status...</p>
        ) : linked ? (
          <div className={`rounded-2xl border p-4 ${theme.border} ${theme.panel}`}>
            <p className="text-sm font-semibold text-gray-900">
              {status?.telegramUsername ? `@${status.telegramUsername}` : status?.firstName ?? 'Linked account'}
            </p>
            <p className="mt-1 text-sm text-gray-600">
              Linked {status?.linkedAt ? formatDateTime(status.linkedAt) : 'recently'}.
            </p>
          </div>
        ) : (
          <div className="rounded-2xl border border-dashed border-gray-200 bg-gray-50 px-4 py-4 text-sm text-gray-600">
            Telegram is optional. In-app notifications continue to work even if you never link it.
          </div>
        )}

        {connectToken ? (
          <div className="rounded-2xl border border-gray-100 bg-gray-50/80 p-4">
            <p className="text-sm font-semibold text-gray-900">Connect instructions</p>
            <p className="mt-2 text-sm text-gray-600">
              Open the bot link below and press <span className="font-semibold">Start</span>. This token expires at{' '}
              {formatDateTime(connectToken.expiresAt)}.
            </p>
            {connectToken.connectUrl ? (
              <a
                href={connectToken.connectUrl}
                target="_blank"
                rel="noreferrer"
                className={`mt-3 inline-flex items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold transition-colors ${theme.button}`}
              >
                Open Telegram bot
              </a>
            ) : (
              <div className="mt-3 rounded-xl border border-amber-200 bg-amber-50 px-3 py-3 text-sm text-amber-700">
                Backend has not exposed a bot username yet. Your one-time token is ready:
                <code className="mt-2 block overflow-x-auto rounded-lg bg-white px-3 py-2 text-xs text-gray-700">
                  {connectToken.token}
                </code>
              </div>
            )}
          </div>
        ) : null}

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => void onRefresh()}
            disabled={loading || actionLoading}
            className={`inline-flex items-center justify-center rounded-xl border px-4 py-2 text-sm font-medium transition-colors disabled:opacity-60 ${theme.buttonSoft}`}
          >
            Refresh status
          </button>
          {!linked ? (
            <button
              type="button"
              onClick={() => void onConnect()}
              disabled={loading || actionLoading}
              className={`inline-flex items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold transition-colors disabled:opacity-60 ${theme.button}`}
            >
              {actionLoading ? 'Preparing...' : 'Connect Telegram'}
            </button>
          ) : (
            <button
              type="button"
              onClick={() => void onUnlink()}
              disabled={loading || actionLoading}
              className="inline-flex items-center justify-center rounded-xl border border-rose-200 px-4 py-2 text-sm font-semibold text-rose-700 transition-colors hover:bg-rose-50 disabled:opacity-60"
            >
              {actionLoading ? 'Working...' : 'Unlink'}
            </button>
          )}
        </div>
      </div>
    </section>
  );
}

export function NotificationWorkspace({ role }: NotificationWorkspaceProps) {
  const theme = THEMES[role];
  const showPreferences = role === 'teacher';

  const [unreadOnly, setUnreadOnly] = useState(false);
  const [eventFilter, setEventFilter] = useState<NotificationEventType | 'all'>('all');

  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [notificationsLoading, setNotificationsLoading] = useState(true);
  const [notificationsError, setNotificationsError] = useState('');
  const [actionError, setActionError] = useState('');
  const [markingAll, setMarkingAll] = useState(false);

  const [preferences, setPreferences] = useState<NotificationPreference[]>([]);
  const [preferencesLoading, setPreferencesLoading] = useState(false);
  const [preferencesError, setPreferencesError] = useState('');
  const [preferencesSaveError, setPreferencesSaveError] = useState('');
  const [preferencesSaving, setPreferencesSaving] = useState(false);
  const [telegramStatus, setTelegramStatus] = useState<TelegramLinkStatus | null>(null);
  const [telegramConnectToken, setTelegramConnectToken] =
    useState<TelegramConnectTokenResponse | null>(null);
  const [telegramLoading, setTelegramLoading] = useState(true);
  const [telegramActionLoading, setTelegramActionLoading] = useState(false);
  const [telegramError, setTelegramError] = useState('');
  const [telegramActionError, setTelegramActionError] = useState('');

  const unreadCount = useMemo(
    () => notifications.filter((notification) => !notification.read).length,
    [notifications],
  );

  async function loadNotifications() {
    setNotificationsLoading(true);
    setNotificationsError('');
    try {
      const response = await listNotifications({
        unread: unreadOnly || undefined,
        eventType: eventFilter === 'all' ? undefined : eventFilter,
        page: 0,
        size: 100,
      });
      setNotifications(response.content);
    } catch (error) {
      setNotificationsError(
        error instanceof ApiError ? error.message : 'Could not load notifications.',
      );
    } finally {
      setNotificationsLoading(false);
    }
  }

  async function loadPreferences() {
    if (!showPreferences) return;

    setPreferencesLoading(true);
    setPreferencesError('');
    try {
      const response = await listNotificationPreferences();
      setPreferences(response);
    } catch (error) {
      setPreferencesError(
        error instanceof ApiError ? error.message : 'Could not load notification preferences.',
      );
    } finally {
      setPreferencesLoading(false);
    }
  }

  async function loadTelegramStatus() {
    setTelegramLoading(true);
    setTelegramError('');
    try {
      const response = await getTelegramLinkStatus();
      setTelegramStatus(response);
      if (response.linked) {
        setTelegramConnectToken(null);
      }
    } catch (error) {
      setTelegramError(
        error instanceof ApiError ? error.message : 'Could not load Telegram link status.',
      );
    } finally {
      setTelegramLoading(false);
    }
  }

  async function handleTelegramConnect() {
    setTelegramActionLoading(true);
    setTelegramActionError('');
    try {
      const response = await createTelegramConnectToken();
      setTelegramConnectToken(response);
    } catch (error) {
      setTelegramActionError(
        error instanceof ApiError ? error.message : 'Could not prepare Telegram connect link.',
      );
    } finally {
      setTelegramActionLoading(false);
    }
  }

  async function handleTelegramUnlink() {
    setTelegramActionLoading(true);
    setTelegramActionError('');
    try {
      const response = await unlinkTelegram();
      setTelegramStatus(response);
      setTelegramConnectToken(null);
    } catch (error) {
      setTelegramActionError(
        error instanceof ApiError ? error.message : 'Could not unlink Telegram right now.',
      );
    } finally {
      setTelegramActionLoading(false);
    }
  }

  async function handleMarkRead(notificationId: string) {
    setActionError('');
    try {
      const updated = await markNotificationRead(notificationId);
      setNotifications((current) =>
        current.map((notification) =>
          notification.id === notificationId ? updated : notification,
        ),
      );
    } catch (error) {
      setActionError(
        error instanceof ApiError ? error.message : 'Could not mark notification as read.',
      );
    }
  }

  async function handleMarkAllRead() {
    setMarkingAll(true);
    setActionError('');
    try {
      await markAllNotificationsRead();
      await loadNotifications();
    } catch (error) {
      setActionError(
        error instanceof ApiError ? error.message : 'Could not mark all notifications as read.',
      );
    } finally {
      setMarkingAll(false);
    }
  }

  function handlePreferenceToggle(
    id: string,
    field: 'enabled' | 'viaInApp' | 'viaTelegram',
    value: boolean,
  ) {
    setPreferences((current) =>
      current.map((preference) =>
        preference.id === id ? { ...preference, [field]: value } : preference,
      ),
    );
  }

  async function handleSavePreferences() {
    setPreferencesSaving(true);
    setPreferencesSaveError('');
    try {
      const updated = await updateNotificationPreferences(
        preferences.map((preference) => ({
          targetRole: preference.targetRole,
          eventType: preference.eventType,
          viaInApp: preference.viaInApp,
          viaTelegram: preference.viaTelegram,
          isEnabled: preference.enabled,
        })),
      );
      setPreferences(updated);
    } catch (error) {
      setPreferencesSaveError(
        error instanceof ApiError ? error.message : 'Could not save notification preferences.',
      );
    } finally {
      setPreferencesSaving(false);
    }
  }

  useEffect(() => {
    void loadNotifications();
  }, [unreadOnly, eventFilter]);

  useEffect(() => {
    if (showPreferences) {
      void loadPreferences();
    }
  }, [showPreferences]);

  useEffect(() => {
    void loadTelegramStatus();
  }, []);

  const headingText =
    role === 'teacher'
      ? 'Track in-app updates for families and students, and tune delivery preferences.'
      : role === 'parent'
        ? 'See school updates tied to your linked child and mark them as read.'
        : 'See your latest academic alerts and class updates in one feed.';

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Notifications</h1>
          <p className="text-sm text-gray-500">{headingText}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => void loadNotifications()}
            className={`inline-flex items-center justify-center rounded-xl border px-4 py-2 text-sm font-medium transition-colors ${theme.buttonSoft}`}
          >
            Refresh
          </button>
          <button
            type="button"
            onClick={() => void handleMarkAllRead()}
            disabled={markingAll || unreadCount === 0}
            className={`inline-flex items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold transition-colors disabled:opacity-60 ${theme.button}`}
          >
            {markingAll ? 'Marking...' : 'Mark all read'}
          </button>
        </div>
      </div>

      {!showPreferences ? (
        <TelegramPanel
          role={role}
          status={telegramStatus}
          connectToken={telegramConnectToken}
          loading={telegramLoading}
          actionLoading={telegramActionLoading}
          error={telegramError}
          actionError={telegramActionError}
          theme={theme}
          onRefresh={loadTelegramStatus}
          onConnect={handleTelegramConnect}
          onUnlink={handleTelegramUnlink}
        />
      ) : null}

      <div className={`grid gap-4 ${showPreferences ? 'xl:grid-cols-[minmax(0,1fr),380px]' : ''}`}>
        <section className={`rounded-3xl border bg-white shadow-sm ${theme.border}`}>
          <div className={`border-b p-5 ${theme.border}`}>
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-lg font-semibold text-gray-900">Inbox</h2>
                <p className="mt-1 text-sm text-gray-500">
                  {notificationsLoading
                    ? 'Refreshing your notification feed...'
                    : `${notifications.length} item${notifications.length === 1 ? '' : 's'}${unreadCount > 0 ? `, ${unreadCount} unread` : ''}`}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => setUnreadOnly(false)}
                  className={`rounded-xl border px-3 py-2 text-sm font-medium transition-colors ${
                    !unreadOnly ? theme.button : 'border-gray-200 bg-white text-gray-600 hover:bg-gray-50'
                  }`}
                >
                  All
                </button>
                <button
                  type="button"
                  onClick={() => setUnreadOnly(true)}
                  className={`rounded-xl border px-3 py-2 text-sm font-medium transition-colors ${
                    unreadOnly ? theme.button : 'border-gray-200 bg-white text-gray-600 hover:bg-gray-50'
                  }`}
                >
                  Unread
                </button>
                <select
                  value={eventFilter}
                  onChange={(event) =>
                    setEventFilter(event.target.value as NotificationEventType | 'all')
                  }
                  className="input-base min-w-[190px]"
                >
                  <option value="all">All events</option>
                  {EVENT_OPTIONS.map((eventType) => (
                    <option key={eventType} value={eventType}>
                      {EVENT_LABELS[eventType]}
                    </option>
                  ))}
                </select>
              </div>
            </div>
          </div>

          {notificationsError ? (
            <div className="m-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {notificationsError}
            </div>
          ) : null}

          {actionError ? (
            <div className="mx-4 mt-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {actionError}
            </div>
          ) : null}

          <div className="p-4">
            {notificationsLoading ? (
              <p className="text-sm text-gray-400">Loading notifications...</p>
            ) : notifications.length === 0 ? (
              <EmptyState
                title="No notifications yet"
                description="New lesson, homework, test, and attendance alerts will appear here when they are created."
              />
            ) : (
              <div className="space-y-3">
                {notifications.map((notification) => (
                  <article
                    key={notification.id}
                    className={`rounded-2xl border p-4 shadow-sm transition-colors ${
                      notification.read
                        ? 'border-gray-100 bg-white'
                        : `${theme.border} ${theme.panel}`
                    }`}
                  >
                    <div className="flex flex-wrap items-start justify-between gap-3">
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span
                            className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${theme.badge}`}
                          >
                            {EVENT_LABELS[notification.eventType]}
                          </span>
                          {!notification.read ? (
                            <span className="rounded-full bg-rose-50 px-2 py-0.5 text-[10px] font-semibold text-rose-600">
                              Unread
                            </span>
                          ) : null}
                          {notification.relatedEntityType ? (
                            <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[10px] font-semibold text-gray-500">
                              {notification.relatedEntityType}
                            </span>
                          ) : null}
                        </div>
                        <h3 className="mt-3 text-base font-semibold text-gray-900">
                          {notification.title}
                        </h3>
                        <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-gray-600">
                          {notification.body}
                        </p>
                      </div>
                      <div className="text-right">
                        <p className="text-xs text-gray-400">
                          {formatDateTime(notification.createdAt)}
                        </p>
                        {!notification.read ? (
                          <button
                            type="button"
                            onClick={() => void handleMarkRead(notification.id)}
                            className={`mt-3 inline-flex items-center justify-center rounded-xl border px-3 py-2 text-xs font-semibold transition-colors ${theme.buttonSoft}`}
                          >
                            Mark read
                          </button>
                        ) : (
                          <p className="mt-3 text-xs text-gray-400">
                            Read {formatDateTime(notification.readAt)}
                          </p>
                        )}
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>
        </section>

        {showPreferences ? (
          <div className="space-y-4">
            <TelegramPanel
              role={role}
              status={telegramStatus}
              connectToken={telegramConnectToken}
              loading={telegramLoading}
              actionLoading={telegramActionLoading}
              error={telegramError}
              actionError={telegramActionError}
              theme={theme}
              onRefresh={loadTelegramStatus}
              onConnect={handleTelegramConnect}
              onUnlink={handleTelegramUnlink}
            />
            <PreferencesPanel
              preferences={preferences}
              loading={preferencesLoading}
              saving={preferencesSaving}
              error={preferencesError}
              saveError={preferencesSaveError}
              theme={theme}
              onToggle={handlePreferenceToggle}
              onSave={handleSavePreferences}
            />
          </div>
        ) : null}
      </div>
    </div>
  );
}
