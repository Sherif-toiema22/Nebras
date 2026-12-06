export interface SubscriptionRow {
  studentId: number;
  fullName: string;
  amount: number;
  paid: boolean;
  paidAt: string | null;
  siblingDiscount: boolean;
}

export interface SubscriptionSheet {
  month: string;
  fee: number;
  discountPercent: number;
  rows: SubscriptionRow[];
  expectedTotal: number;
  paidTotal: number;
  paidCount: number;
  unpaidCount: number;
}

export interface StudentSubscription {
  month: string;
  amount: number;
  paid: boolean;
  paidAt: string | null;
  siblingDiscount: boolean;
}

/** مبلغ بالجنيه المصري، مثل: ٢٠٠٫٠٠ ج.م. */
export function formatMoney(value: number): string {
  return new Intl.NumberFormat('ar-EG', { style: 'currency', currency: 'EGP' }).format(value);
}
