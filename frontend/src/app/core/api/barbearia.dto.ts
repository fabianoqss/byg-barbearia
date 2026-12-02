export interface Offering {
  readonly id: number;
  readonly name: string;
  readonly durationMinutes: number;
  readonly price: number;
}

export interface Barber {
  readonly id: number;
  readonly name: string;
}

export type DayOfWeek =
  'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';

export interface BusinessHours {
  readonly timeZone: string;
  readonly slotMinutes: number;
  readonly bookingWindowDays: number;
  readonly days: readonly {
    readonly dayOfWeek: DayOfWeek;
    readonly opensAt: string;
    readonly closesAt: string;
  }[];
  readonly breaks: readonly { readonly startsAt: string; readonly endsAt: string }[];
}
