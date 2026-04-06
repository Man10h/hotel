import { useEffect, useMemo, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import PageState from "../../components/ui/PageState";
import * as paymentService from "../../services/paymentService";
import type { PaymentResultResponse } from "../../types/api";
import { formatCurrency } from "../../utils/format";

const MAX_POLL_ATTEMPTS = 6;
const POLL_INTERVAL_MS = 2000;

function getStatusMessage(status: PaymentResultResponse["status"]) {
  if (status === "SUCCESS") return "Payment successful";
  if (status === "FAILED") return "Payment failed";
  if (status === "CANCELLED") return "Payment canceled";
  if (status === "REFUNDED") return "Payment refunded";
  return "Payment is being processed";
}

export default function PaymentResultPage() {
  const [searchParams] = useSearchParams();
  const [payment, setPayment] = useState<PaymentResultResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const txnRef = searchParams.get("vnp_TxnRef")?.trim() ?? "";
  const vnpResponseCode = searchParams.get("vnp_ResponseCode");

  useEffect(() => {
    if (!txnRef) {
      setLoading(false);
      setError("Missing transaction reference from VNPay return URL.");
      return;
    }

    let cancelled = false;
    let timer: ReturnType<typeof setTimeout> | null = null;

    const fetchResult = async (attempt: number) => {
      try {
        if (attempt === 1) {
          setLoading(true);
          setError(null);
        }

        const result = await paymentService.getPaymentResult(txnRef);
        if (cancelled) return;

        setPayment(result);

        if (result.status === "PENDING" && attempt < MAX_POLL_ATTEMPTS) {
          setSyncing(true);
          timer = setTimeout(() => {
            void fetchResult(attempt + 1);
          }, POLL_INTERVAL_MS);
          return;
        }

        setSyncing(false);
        setLoading(false);
      } catch (err) {
        if (cancelled) return;
        setLoading(false);
        setSyncing(false);
        setError(err instanceof Error ? err.message : "Cannot load payment result.");
      }
    };

    void fetchResult(1);

    return () => {
      cancelled = true;
      if (timer) clearTimeout(timer);
    };
  }, [txnRef]);

  const statusMessage = useMemo(() => {
    if (!payment) return "";
    return getStatusMessage(payment.status);
  }, [payment]);

  if (loading && !payment) {
    return <PageState title="Checking payment status..." description="Waiting for VNPay confirmation." />;
  }

  if (error) {
    return (
      <section className="space-y-4">
        <PageState title="Cannot load payment result" description={error} />
        <div className="flex flex-wrap gap-3">
          <Link to="/bookings" className="rounded-xl bg-brand-600 px-4 py-2 font-semibold text-white hover:bg-brand-700">
            Back to My Bookings
          </Link>
          <Link to="/" className="rounded-xl border border-brand-200 px-4 py-2 font-semibold text-brand-700 hover:bg-brand-50">
            Back to Home
          </Link>
        </div>
      </section>
    );
  }

  if (!payment) {
    return <PageState title="No payment data" description="Could not find payment details." />;
  }

  return (
    <section className="mx-auto max-w-2xl space-y-5 rounded-3xl border border-brand-100 bg-white p-6 shadow-card">
      <div className="space-y-1">
        <h1 className="text-3xl font-black text-brand-900">{statusMessage}</h1>
        <p className="text-sm text-slate-600">
          Final status is taken from backend database (IPN update).
        </p>
      </div>

      {syncing ? (
        <p className="rounded-xl border border-amber-200 bg-amber-50 p-3 text-sm text-amber-800">
          VNPay return received. Waiting for IPN sync from payment gateway...
        </p>
      ) : null}

      <div className="grid gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-2">
        <p className="text-sm text-slate-700">
          <span className="font-semibold">Status:</span> {payment.status}
        </p>
        <p className="text-sm text-slate-700">
          <span className="font-semibold">Amount:</span> {formatCurrency(payment.amount)}
        </p>
        <p className="text-sm text-slate-700">
          <span className="font-semibold">Booking ID:</span> {payment.bookingId}
        </p>
        <p className="text-sm text-slate-700">
          <span className="font-semibold">Txn Ref:</span> {payment.txnRef}
        </p>
        <p className="text-sm text-slate-700">
          <span className="font-semibold">VNPay Response Code:</span> {vnpResponseCode ?? "N/A"}
        </p>
        <p className="text-sm text-slate-700">
          <span className="font-semibold">Transaction No:</span> {payment.transactionId ?? "N/A"}
        </p>
      </div>

      <div className="flex flex-wrap gap-3">
        <Link to="/bookings" className="rounded-xl bg-brand-600 px-4 py-2 font-semibold text-white hover:bg-brand-700">
          My Bookings
        </Link>
        <Link to="/" className="rounded-xl border border-brand-200 px-4 py-2 font-semibold text-brand-700 hover:bg-brand-50">
          Back to Home
        </Link>
      </div>
    </section>
  );
}
