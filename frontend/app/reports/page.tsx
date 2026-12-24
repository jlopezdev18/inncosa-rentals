import type { Metadata } from 'next';
import { ReportsDashboard, type ReportTab } from '@/features/reports/reports-dashboard';

export const metadata: Metadata = { title: 'Reportes | Inncosa Rentas' };
const tabs: ReportTab[] = ['equipment', 'clients', 'balances', 'finance'];
export default async function ReportsPage({ searchParams }: { searchParams: Promise<{ tab?: string }> }) {
  const { tab } = await searchParams;
  const initialTab = tabs.find((value) => value === tab) ?? 'equipment';
  return <ReportsDashboard key={initialTab} initialTab={initialTab} />;
}
