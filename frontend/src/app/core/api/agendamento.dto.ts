export interface Availability {
  readonly date: string;
  readonly barberId: number;
  readonly offeringId: number;
  readonly slots: readonly { readonly startAt: string; readonly time: string }[];
}

export interface CreateAppointment {
  readonly barberId: number;
  readonly offeringId: number;
  readonly startAt: string;
}

interface AppointmentDetails {
  readonly id: number;
  readonly offeringName: string;
  readonly price: number;
  readonly startAt: string;
  readonly endAt: string;
  readonly status: 'SCHEDULED' | 'CANCELLED';
}

export interface Appointment extends AppointmentDetails {
  readonly barberId: number;
  readonly barberName: string;
}

export interface BarberAppointment extends AppointmentDetails {
  readonly customerName: string;
  readonly customerPhone: string;
}
