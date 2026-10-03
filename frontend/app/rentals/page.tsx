import type { Metadata } from 'next';
import { RentalList } from '@/features/rentals/rental-list';

export const metadata: Metadata = { title: 'Rentas | Inncosa Rentas' };
export default function RentalsPage() { return <RentalList />; }
