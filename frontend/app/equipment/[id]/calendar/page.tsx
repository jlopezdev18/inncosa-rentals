import type { Metadata } from 'next';
import { CalendarView } from '@/features/calendar/calendar-view';
export const metadata: Metadata = { title: 'Calendario de máquina | Inncosa Rentas' };
export default async function EquipmentCalendarPage({ params, searchParams }: {
  params: Promise<{ id: string }>; searchParams: Promise<{ date?: string }>;
}) {
  const { id } = await params;
  const { date } = await searchParams;
  const parsed = date && /^\d{4}-\d{2}-\d{2}$/.test(date) ? new Date(`${date}T00:00:00Z`) : null;
  const initialDate = parsed && !Number.isNaN(parsed.getTime()) && parsed.toISOString().slice(0, 10) === date ? date : undefined;
  return <CalendarView key={`${id}:${initialDate ?? 'today'}`} equipmentId={id} initialDate={initialDate} />;
}
