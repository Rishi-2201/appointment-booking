export type Role = 'CUSTOMER' | 'PROVIDER' | 'ADMIN';
export type Status = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED';

export interface Session { token: string; userId: number; name: string; role: Role; providerId: number | null; }
export interface Service { id: number; name: string; description: string; durationMinutes: number; price: number; }
export interface Provider { id: number; name: string; title: string; bio: string; services: Service[]; }
export interface Slot { start: string; end: string; available: boolean; }
export interface Booking {
  id: number; providerId: number; providerName: string; serviceId: number; serviceName: string;
  customerName: string; start: string; end: string; status: Status; price: number; notes: string;
}
export interface WaitlistItem { id: number; providerName: string; serviceName: string; start: string; slotOpen: boolean; }
export interface TimeRange { dayOfWeek: string; startTime: string; endTime: string; }
export interface Schedule { workingHours: TimeRange[]; breaks: TimeRange[]; unavailableDates: string[]; }
export interface Utilization {
  providerId: number; providerName: string; appointments: number; cancelled: number;
  bookedMinutes: number; workingMinutes: number; utilizationPercent: number;
}
export interface AppConfig { zone: string; cutoffHours: number; }
