import { Appointment, BarberAppointment } from '../core/api/agendamento.dto';
import { BusinessHours } from '../core/api/barbearia.dto';
import { AuthenticatedUser } from '../core/auth/authenticated-user';

export const CLIENTE_API: AuthenticatedUser = {
  id: 16,
  name: 'Ana Lima',
  email: 'ana@example.com',
  role: 'CUSTOMER',
};

export const BARBEIRO_API: AuthenticatedUser = {
  id: 1,
  name: 'Rafael Moreira',
  email: 'rafael@example.com',
  role: 'BARBER',
};

export const EXPEDIENTE_API: BusinessHours = {
  timeZone: 'America/Recife',
  slotMinutes: 30,
  bookingWindowDays: 5,
  days: [
    { dayOfWeek: 'MONDAY', opensAt: '08:00', closesAt: '18:00' },
    { dayOfWeek: 'TUESDAY', opensAt: '08:00', closesAt: '18:00' },
    { dayOfWeek: 'WEDNESDAY', opensAt: '08:00', closesAt: '18:00' },
    { dayOfWeek: 'THURSDAY', opensAt: '08:00', closesAt: '18:00' },
    { dayOfWeek: 'FRIDAY', opensAt: '08:00', closesAt: '18:00' },
    { dayOfWeek: 'SATURDAY', opensAt: '09:00', closesAt: '15:00' },
  ],
  breaks: [{ startsAt: '12:00', endsAt: '13:00' }],
};

export const SERVICOS_API = [
  { id: 3, name: 'Cabelo + Barba', durationMinutes: 60, price: 65 },
  { id: 9, name: 'Corte', durationMinutes: 30, price: 40.5 },
];

export const BARBEIROS_API = [
  { id: 1, name: 'Rafael Moreira' },
  { id: 2, name: 'Gabriel Alves Martins' },
];

export const AGENDAMENTO_API: Appointment = {
  id: 21,
  barberId: 1,
  barberName: 'Rafael Moreira',
  offeringName: 'Cabelo + Barba',
  price: 65,
  startAt: '2026-12-03T18:00:00Z',
  endAt: '2026-12-03T19:00:00Z',
  status: 'SCHEDULED',
};

export const AGENDAMENTO_BARBEIRO_API: BarberAppointment = {
  id: 21,
  customerName: 'Ana Lima',
  customerPhone: '83912345678',
  offeringName: 'Cabelo + Barba',
  price: 65,
  startAt: '2026-12-03T18:00:00Z',
  endAt: '2026-12-03T19:00:00Z',
  status: 'SCHEDULED',
};
