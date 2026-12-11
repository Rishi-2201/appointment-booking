import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { AppConfig, Booking, Provider, Schedule, Service, Slot, Status, Utilization, WaitlistItem } from './models';

export interface BookingRequest { providerId: number; serviceId: number; start: string; notes?: string; }

/** Every call to the Spring Boot REST API lives here. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  config() { return this.http.get<AppConfig>('/api/config'); }

  services(q = '') { return this.http.get<Service[]>('/api/services', { params: { q } }); }
  saveService(s: Partial<Service>) {
    return s.id ? this.http.put<Service>(`/api/services/${s.id}`, s) : this.http.post<Service>('/api/services', s);
  }
  deleteService(id: number) { return this.http.delete(`/api/services/${id}`); }

  providers(q = '', serviceId?: number) {
    const params: Record<string, string | number> = { q };
    if (serviceId) params['serviceId'] = serviceId;
    return this.http.get<Provider[]>('/api/providers', { params });
  }
  provider(id: number) { return this.http.get<Provider>(`/api/providers/${id}`); }
  createProvider(body: object) { return this.http.post<Provider>('/api/providers', body); }
  assignServices(id: number, serviceIds: number[]) {
    return this.http.put<Provider>(`/api/providers/${id}/services`, { serviceIds });
  }

  schedule(id: number) { return this.http.get<Schedule>(`/api/providers/${id}/availability`); }
  saveSchedule(id: number, s: Schedule) { return this.http.put<Schedule>(`/api/providers/${id}/availability`, s); }
  slots(providerId: number, serviceId: number, date: string) {
    return this.http.get<Slot[]>('/api/availability', { params: { providerId, serviceId, date } });
  }

  book(body: BookingRequest) { return this.http.post<Booking>('/api/bookings', body); }
  booking(id: number) { return this.http.get<Booking>(`/api/bookings/${id}`); }
  myBookings(scope: string) { return this.http.get<Booking[]>('/api/me/bookings', { params: { scope } }); }
  setStatus(id: number, status: Status) { return this.http.patch<Booking>(`/api/bookings/${id}/status`, { status }); }
  reschedule(id: number, start: string) { return this.http.put<Booking>(`/api/bookings/${id}/reschedule`, { start }); }

  joinWaitlist(body: BookingRequest) { return this.http.post<WaitlistItem>('/api/waitlist', body); }
  myWaitlist() { return this.http.get<WaitlistItem[]>('/api/me/waitlist'); }
  utilization(from: string, to: string) {
    return this.http.get<Utilization[]>('/api/reports/utilization', { params: { from, to } });
  }
}
