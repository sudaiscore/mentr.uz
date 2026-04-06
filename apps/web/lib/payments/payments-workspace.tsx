'use client';

import { useEffect, useMemo, useState } from 'react';
import {
  addManualPaymentTransaction,
  cancelPayment,
  generateMonthlyPayments,
  getPayment,
  listPayments,
  type PaymentDetail,
  type PaymentListItem,
  type PaymentMethod,
  type PaymentStatus,
} from '@/lib/api/payments';
import { listGroups, type GroupListItem } from '@/lib/api/groups';
import { ApiError } from '@/lib/api/client';
import { formatDateTime, formatShortDate } from '@/lib/student/student-utils';

type PaymentRole = 'teacher' | 'parent' | 'student';

interface PaymentsWorkspaceProps {
  role: PaymentRole;
}

const STATUS_LABELS: Record<PaymentStatus, string> = {
  unpaid: 'Unpaid',
  partial: 'Partial',
  paid: 'Paid',
  overdue: 'Overdue',
  cancelled: 'Cancelled',
};

const STATUS_STYLES: Record<PaymentStatus, string> = {
  unpaid: 'bg-gray-100 text-gray-700',
  partial: 'bg-amber-50 text-amber-700',
  paid: 'bg-green-50 text-green-700',
  overdue: 'bg-rose-50 text-rose-700',
  cancelled: 'bg-slate-100 text-slate-500',
};

const METHOD_LABELS: Record<PaymentMethod, string> = {
  cash: 'Cash',
  click: 'Click',
  payme: 'Payme',
};

const THEMES: Record<
  PaymentRole,
  {
    accent: string;
    button: string;
    buttonSoft: string;
    border: string;
    panel: string;
    badge: string;
  }
> = {
  teacher: {
    accent: 'text-indigo-600',
    button: 'bg-indigo-600 text-white hover:bg-indigo-700',
    buttonSoft: 'border-indigo-200 text-indigo-700 hover:bg-indigo-50',
    border: 'border-indigo-100',
    panel: 'bg-indigo-50/70',
    badge: 'bg-indigo-50 text-indigo-700',
  },
  parent: {
    accent: 'text-emerald-600',
    button: 'bg-emerald-600 text-white hover:bg-emerald-700',
    buttonSoft: 'border-emerald-200 text-emerald-700 hover:bg-emerald-50',
    border: 'border-emerald-100',
    panel: 'bg-emerald-50/70',
    badge: 'bg-emerald-50 text-emerald-700',
  },
  student: {
    accent: 'text-amber-600',
    button: 'bg-amber-500 text-white hover:bg-amber-600',
    buttonSoft: 'border-amber-200 text-amber-700 hover:bg-amber-50',
    border: 'border-amber-100',
    panel: 'bg-amber-50/70',
    badge: 'bg-amber-50 text-amber-700',
  },
};

function getCurrentMonthValue() {
  return new Date().toISOString().slice(0, 7);
}

function monthValueToApi(value: string) {
  return value ? `${value}-01` : undefined;
}

function formatMoney(value: number) {
  return `${Number(value ?? 0).toLocaleString('en-US')} UZS`;
}

function EmptyState({ title, description }: { title: string; description: string }) {
  return (
    <div className="flex min-h-[220px] flex-col items-center justify-center px-6 py-12 text-center">
      <p className="mb-2 text-lg font-semibold text-gray-900">{title}</p>
      <p className="max-w-md text-sm text-gray-500">{description}</p>
    </div>
  );
}

export function PaymentsWorkspace({ role }: PaymentsWorkspaceProps) {
  const theme = THEMES[role];
  const isTeacher = role === 'teacher';

  const [payments, setPayments] = useState<PaymentListItem[]>([]);
  const [selectedPaymentId, setSelectedPaymentId] = useState<string | null>(null);
  const [selectedPayment, setSelectedPayment] = useState<PaymentDetail | null>(null);
  const [groups, setGroups] = useState<GroupListItem[]>([]);

  const [monthFilter, setMonthFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState<PaymentStatus | 'all'>('all');
  const [groupFilter, setGroupFilter] = useState('');
  const [generateMonth, setGenerateMonth] = useState(getCurrentMonthValue());

  const [amount, setAmount] = useState('');
  const [method, setMethod] = useState<PaymentMethod>('cash');
  const [notes, setNotes] = useState('');

  const [loading, setLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);
  const [error, setError] = useState('');
  const [detailError, setDetailError] = useState('');
  const [actionError, setActionError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');

  const summary = useMemo(() => {
    return payments.reduce(
      (acc, item) => {
        acc.expected += Number(item.expectedAmount ?? 0);
        acc.paid += Number(item.paidAmount ?? 0);
        acc.outstanding += Number(item.outstandingAmount ?? 0);
        if (item.status === 'overdue') acc.overdue += 1;
        return acc;
      },
      { expected: 0, paid: 0, outstanding: 0, overdue: 0 },
    );
  }, [payments]);

  async function loadGroups() {
    if (!isTeacher) return;
    try {
      const response = await listGroups({ page: 0, size: 100 });
      setGroups(response.content);
    } catch {
      setGroups([]);
    }
  }

  async function loadDetail(id: string) {
    setDetailLoading(true);
    setDetailError('');
    try {
      const detail = await getPayment(id);
      setSelectedPayment(detail);
      setSelectedPaymentId(id);
    } catch (err) {
      setDetailError(err instanceof ApiError ? err.message : 'Could not load payment detail.');
      setSelectedPayment(null);
    } finally {
      setDetailLoading(false);
    }
  }

  async function loadPayments(preferredId?: string | null) {
    setLoading(true);
    setError('');
    setActionError('');
    try {
      const response = await listPayments({
        month: monthValueToApi(monthFilter),
        groupId: isTeacher && groupFilter ? groupFilter : undefined,
        status: statusFilter === 'all' ? undefined : statusFilter,
        page: 0,
        size: 100,
      });
      setPayments(response.content);

      const nextId =
        preferredId ??
        (selectedPaymentId && response.content.some((item) => item.id === selectedPaymentId)
          ? selectedPaymentId
          : response.content[0]?.id ?? null);

      if (nextId) {
        await loadDetail(nextId);
      } else {
        setSelectedPaymentId(null);
        setSelectedPayment(null);
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not load payments.');
      setPayments([]);
      setSelectedPaymentId(null);
      setSelectedPayment(null);
    } finally {
      setLoading(false);
    }
  }

  async function handleGenerate() {
    if (!generateMonth) {
      setActionError('Choose a billing month first.');
      return;
    }

    setActionLoading(true);
    setActionError('');
    setSuccessMessage('');
    try {
      const result = await generateMonthlyPayments(`${generateMonth}-01`);
      setSuccessMessage(
        `${result.created} payment record${result.created === 1 ? '' : 's'} created, ${result.skipped} skipped.`,
      );
      setMonthFilter(generateMonth);
      await loadPayments();
    } catch (err) {
      setActionError(err instanceof ApiError ? err.message : 'Could not generate monthly payments.');
    } finally {
      setActionLoading(false);
    }
  }

  async function handleAddTransaction(event: React.FormEvent) {
    event.preventDefault();
    if (!selectedPayment) return;

    const parsedAmount = Number(amount);
    if (!Number.isFinite(parsedAmount) || parsedAmount <= 0) {
      setActionError('Enter a valid payment amount.');
      return;
    }

    setActionLoading(true);
    setActionError('');
    setSuccessMessage('');
    try {
      const updated = await addManualPaymentTransaction(selectedPayment.id, {
        amount: parsedAmount,
        method,
        notes: notes.trim() || undefined,
      });
      setSelectedPayment(updated);
      setAmount('');
      setNotes('');
      setSuccessMessage('Manual payment recorded successfully.');
      await loadPayments(updated.id);
    } catch (err) {
      setActionError(err instanceof ApiError ? err.message : 'Could not add payment transaction.');
    } finally {
      setActionLoading(false);
    }
  }

  async function handleCancelPayment() {
    if (!selectedPayment) return;
    if (!window.confirm('Cancel this payment record? This is only allowed before any transaction exists.')) {
      return;
    }

    setActionLoading(true);
    setActionError('');
    setSuccessMessage('');
    try {
      const updated = await cancelPayment(selectedPayment.id);
      setSelectedPayment(updated);
      setSuccessMessage('Payment was cancelled.');
      await loadPayments(updated.id);
    } catch (err) {
      setActionError(err instanceof ApiError ? err.message : 'Could not cancel this payment.');
    } finally {
      setActionLoading(false);
    }
  }

  useEffect(() => {
    if (isTeacher) {
      void loadGroups();
    }
  }, [isTeacher]);

  useEffect(() => {
    void loadPayments();
  }, [monthFilter, statusFilter, groupFilter]);

  const heading =
    role === 'teacher'
      ? 'Generate monthly charges, record cash payments, and track who is overdue.'
      : role === 'parent'
        ? 'See your linked child payment records and what is still outstanding.'
        : 'Track your monthly tuition records and see what is due next.';

  const detailTitle = selectedPayment
    ? `${selectedPayment.studentFullName}${selectedPayment.groupName ? ` • ${selectedPayment.groupName}` : ''}`
    : null;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Payments</h1>
          <p className="text-sm text-gray-500">{heading}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => void loadPayments()}
            className={`inline-flex items-center justify-center rounded-xl border px-4 py-2 text-sm font-medium transition-colors ${theme.buttonSoft}`}
          >
            Refresh
          </button>
          {isTeacher ? (
            <div className="flex flex-wrap items-center gap-2 rounded-2xl border border-gray-200 bg-white px-3 py-2">
              <input
                type="month"
                value={generateMonth}
                onChange={(event) => setGenerateMonth(event.target.value)}
                className="input-base"
              />
              <button
                type="button"
                onClick={() => void handleGenerate()}
                disabled={actionLoading}
                className={`inline-flex items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold transition-colors disabled:opacity-60 ${theme.button}`}
              >
                {actionLoading ? 'Working...' : 'Generate month'}
              </button>
            </div>
          ) : null}
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <article className={`rounded-3xl border bg-white p-5 shadow-sm ${theme.border}`}>
          <p className="text-xs font-semibold uppercase tracking-[0.22em] text-gray-400">Expected</p>
          <p className="mt-3 text-2xl font-semibold text-gray-900">{formatMoney(summary.expected)}</p>
        </article>
        <article className={`rounded-3xl border bg-white p-5 shadow-sm ${theme.border}`}>
          <p className="text-xs font-semibold uppercase tracking-[0.22em] text-gray-400">Collected</p>
          <p className="mt-3 text-2xl font-semibold text-gray-900">{formatMoney(summary.paid)}</p>
        </article>
        <article className={`rounded-3xl border bg-white p-5 shadow-sm ${theme.border}`}>
          <p className="text-xs font-semibold uppercase tracking-[0.22em] text-gray-400">Outstanding</p>
          <p className="mt-3 text-2xl font-semibold text-gray-900">{formatMoney(summary.outstanding)}</p>
          <p className="mt-2 text-xs text-gray-500">{summary.overdue} overdue record{summary.overdue === 1 ? '' : 's'}</p>
        </article>
      </div>

      {actionError ? (
        <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{actionError}</div>
      ) : null}
      {successMessage ? (
        <div className={`rounded-2xl border px-4 py-3 text-sm ${theme.border} ${theme.panel} ${theme.accent}`}>
          {successMessage}
        </div>
      ) : null}

      <div className="grid gap-4 xl:grid-cols-[minmax(0,1.15fr),minmax(360px,0.85fr)]">
        <section className={`rounded-3xl border bg-white shadow-sm ${theme.border}`}>
          <div className={`border-b p-5 ${theme.border}`}>
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-lg font-semibold text-gray-900">Payment ledger</h2>
                <p className="mt-1 text-sm text-gray-500">
                  {loading ? 'Refreshing payment records...' : `${payments.length} record${payments.length === 1 ? '' : 's'} loaded`}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                <select
                  value={statusFilter}
                  onChange={(event) => setStatusFilter(event.target.value as PaymentStatus | 'all')}
                  className="input-base min-w-[160px]"
                >
                  <option value="all">All statuses</option>
                  {Object.entries(STATUS_LABELS).map(([status, label]) => (
                    <option key={status} value={status}>
                      {label}
                    </option>
                  ))}
                </select>
                <input
                  type="month"
                  value={monthFilter}
                  onChange={(event) => setMonthFilter(event.target.value)}
                  className="input-base"
                />
                {isTeacher ? (
                  <select
                    value={groupFilter}
                    onChange={(event) => setGroupFilter(event.target.value)}
                    className="input-base min-w-[180px]"
                  >
                    <option value="">All groups</option>
                    {groups.map((group) => (
                      <option key={group.id} value={group.id}>
                        {group.name}
                      </option>
                    ))}
                  </select>
                ) : null}
              </div>
            </div>
          </div>

          {error ? (
            <div className="m-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {error}
            </div>
          ) : null}

          <div className="p-4">
            {loading ? (
              <p className="text-sm text-gray-400">Loading payments...</p>
            ) : payments.length === 0 ? (
              <EmptyState
                title={isTeacher ? 'No payment records yet' : 'No payment records available'}
                description={
                  isTeacher
                    ? 'Generate the billing month to create charges for active group students.'
                    : 'Once your teacher creates monthly payment records, they will appear here.'
                }
              />
            ) : (
              <div className="space-y-3">
                {payments.map((payment) => {
                  const active = payment.id === selectedPaymentId;
                  return (
                    <button
                      key={payment.id}
                      type="button"
                      onClick={() => void loadDetail(payment.id)}
                      className={`w-full rounded-2xl border p-4 text-left transition-colors ${active ? `${theme.border} ${theme.panel}` : 'border-gray-100 bg-white hover:bg-gray-50'}`}
                    >
                      <div className="flex flex-wrap items-start justify-between gap-3">
                        <div>
                          <div className="flex flex-wrap items-center gap-2">
                            <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${STATUS_STYLES[payment.status]}`}>
                              {STATUS_LABELS[payment.status]}
                            </span>
                            <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${theme.badge}`}>
                              {formatShortDate(payment.billingMonth)}
                            </span>
                          </div>
                          <h3 className="mt-3 text-base font-semibold text-gray-900">{payment.studentFullName}</h3>
                          <p className="mt-1 text-sm text-gray-500">{payment.groupName ?? 'Direct billing'}</p>
                        </div>
                        <div className="text-right">
                          <p className="text-sm font-semibold text-gray-900">{formatMoney(payment.outstandingAmount)}</p>
                          <p className="mt-1 text-xs text-gray-400">Due {formatShortDate(payment.dueDate)}</p>
                        </div>
                      </div>
                      <div className="mt-4 grid gap-2 text-xs text-gray-500 sm:grid-cols-3">
                        <p>Expected: {formatMoney(payment.expectedAmount)}</p>
                        <p>Paid: {formatMoney(payment.paidAmount)}</p>
                        <p>Updated: {formatDateTime(payment.updatedAt)}</p>
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </section>
        <section className={`rounded-3xl border bg-white shadow-sm ${theme.border}`}>
          <div className={`border-b p-5 ${theme.border}`}>
            <h2 className="text-lg font-semibold text-gray-900">{detailTitle ?? 'Payment detail'}</h2>
            <p className="mt-1 text-sm text-gray-500">
              {selectedPayment ? 'Inspect transactions, due dates, and current status.' : 'Select a payment record to inspect it.'}
            </p>
          </div>

          {detailError ? (
            <div className="m-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {detailError}
            </div>
          ) : null}

          <div className="p-4">
            {detailLoading ? (
              <p className="text-sm text-gray-400">Loading detail...</p>
            ) : !selectedPayment ? (
              <EmptyState
                title="No payment selected"
                description="Pick a payment record from the list to see the ledger detail and transactions."
              />
            ) : (
              <div className="space-y-4">
                <div className="grid gap-3 sm:grid-cols-2">
                  <article className="rounded-2xl border border-gray-100 bg-gray-50/80 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">Status</p>
                    <div className="mt-3 flex items-center gap-2">
                      <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${STATUS_STYLES[selectedPayment.status]}`}>
                        {STATUS_LABELS[selectedPayment.status]}
                      </span>
                      <span className="text-xs text-gray-500">Due {formatShortDate(selectedPayment.dueDate)}</span>
                    </div>
                  </article>
                  <article className="rounded-2xl border border-gray-100 bg-gray-50/80 p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">Billing month</p>
                    <p className="mt-3 text-sm font-semibold text-gray-900">{formatShortDate(selectedPayment.billingMonth)}</p>
                    <p className="mt-1 text-xs text-gray-500">Created {formatDateTime(selectedPayment.createdAt)}</p>
                  </article>
                </div>

                <div className="grid gap-3 sm:grid-cols-3">
                  <article className="rounded-2xl border border-gray-100 bg-white p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">Expected</p>
                    <p className="mt-3 text-lg font-semibold text-gray-900">{formatMoney(selectedPayment.expectedAmount)}</p>
                  </article>
                  <article className="rounded-2xl border border-gray-100 bg-white p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">Paid</p>
                    <p className="mt-3 text-lg font-semibold text-gray-900">{formatMoney(selectedPayment.paidAmount)}</p>
                  </article>
                  <article className="rounded-2xl border border-gray-100 bg-white p-4">
                    <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">Outstanding</p>
                    <p className="mt-3 text-lg font-semibold text-gray-900">{formatMoney(selectedPayment.outstandingAmount)}</p>
                  </article>
                </div>

                {isTeacher ? (
                  <div className="rounded-2xl border border-gray-100 bg-gray-50/80 p-4">
                    <div className="flex flex-wrap items-center justify-between gap-3">
                      <div>
                        <h3 className="text-sm font-semibold text-gray-900">Manual transaction</h3>
                        <p className="mt-1 text-xs text-gray-500">Record an in-person or confirmed payment against this month ledger.</p>
                      </div>
                      <button
                        type="button"
                        onClick={() => void handleCancelPayment()}
                        disabled={actionLoading || selectedPayment.transactions.length > 0 || selectedPayment.status === 'cancelled'}
                        className="rounded-xl border border-rose-200 px-3 py-2 text-xs font-semibold text-rose-700 transition-colors hover:bg-rose-50 disabled:opacity-50"
                      >
                        Cancel payment
                      </button>
                    </div>
                    <form onSubmit={handleAddTransaction} className="mt-4 grid gap-3 sm:grid-cols-2">
                      <input
                        type="number"
                        min="0"
                        step="1000"
                        value={amount}
                        onChange={(event) => setAmount(event.target.value)}
                        placeholder="Amount"
                        className="input-base"
                        disabled={actionLoading || selectedPayment.status === 'cancelled'}
                      />
                      <select
                        value={method}
                        onChange={(event) => setMethod(event.target.value as PaymentMethod)}
                        className="input-base"
                        disabled={actionLoading || selectedPayment.status === 'cancelled'}
                      >
                        {Object.entries(METHOD_LABELS).map(([value, label]) => (
                          <option key={value} value={value}>
                            {label}
                          </option>
                        ))}
                      </select>
                      <textarea
                        value={notes}
                        onChange={(event) => setNotes(event.target.value)}
                        rows={3}
                        placeholder="Notes"
                        className="input-base sm:col-span-2"
                        disabled={actionLoading || selectedPayment.status === 'cancelled'}
                      />
                      <div className="flex justify-end sm:col-span-2">
                        <button
                          type="submit"
                          disabled={actionLoading || selectedPayment.status === 'cancelled' || selectedPayment.outstandingAmount <= 0}
                          className={`inline-flex items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold transition-colors disabled:opacity-60 ${theme.button}`}
                        >
                          {actionLoading ? 'Saving...' : 'Add transaction'}
                        </button>
                      </div>
                    </form>
                    {selectedPayment.transactions.length > 0 ? (
                      <p className="mt-3 text-xs text-gray-500">Cancellation is disabled because transactions already exist.</p>
                    ) : null}
                  </div>
                ) : (
                  <div className={`rounded-2xl border p-4 text-sm ${theme.border} ${theme.panel}`}>
                    <p className="font-semibold text-gray-900">Online payment coming soon</p>
                    <p className="mt-1 text-gray-600">
                      This page already shows your current billing status. Online Click and Payme checkout will be added later on top of this ledger.
                    </p>
                  </div>
                )}

                <div>
                  <div className="mb-3 flex items-center justify-between gap-3">
                    <h3 className="text-sm font-semibold text-gray-900">Transactions</h3>
                    <p className="text-xs text-gray-400">{selectedPayment.transactions.length} item{selectedPayment.transactions.length === 1 ? '' : 's'}</p>
                  </div>
                  {selectedPayment.transactions.length === 0 ? (
                    <div className="rounded-2xl border border-dashed border-gray-200 bg-gray-50 px-4 py-6 text-sm text-gray-500">
                      No transactions yet for this payment record.
                    </div>
                  ) : (
                    <div className="space-y-3">
                      {selectedPayment.transactions.map((transaction) => (
                        <article key={transaction.id} className="rounded-2xl border border-gray-100 bg-white p-4">
                          <div className="flex flex-wrap items-start justify-between gap-3">
                            <div>
                              <div className="flex flex-wrap items-center gap-2">
                                <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${theme.badge}`}>
                                  {METHOD_LABELS[transaction.method]}
                                </span>
                                <span className="text-xs text-gray-400">{formatDateTime(transaction.paidAt)}</span>
                              </div>
                              <p className="mt-3 text-sm font-semibold text-gray-900">{formatMoney(transaction.amount)}</p>
                              {transaction.notes ? <p className="mt-2 text-sm text-gray-600">{transaction.notes}</p> : null}
                              {transaction.transactionReference ? (
                                <p className="mt-1 text-xs text-gray-400">Ref: {transaction.transactionReference}</p>
                              ) : null}
                            </div>
                          </div>
                        </article>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        </section>
      </div>
    </div>
  );
}
