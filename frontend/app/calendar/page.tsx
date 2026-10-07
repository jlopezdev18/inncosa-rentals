import type { Metadata } from 'next';
import { CalendarView } from '@/features/calendar/calendar-view';
export const metadata: Metadata = { title: 'Calendario | Inncosa Rentas' };
export default function CalendarPage() { return <CalendarView />; }
