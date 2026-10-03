import type { Metadata } from 'next';
import { RentalForm } from '@/features/rentals/rental-form';

export const metadata: Metadata = { title: 'Nueva renta | Inncosa Rentas' };
export default function NewRentalPage() { return <RentalForm />; }
