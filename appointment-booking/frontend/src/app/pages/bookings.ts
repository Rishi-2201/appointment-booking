import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Booking, Status, WaitlistItem } from '../core/models';
import { ZoneService } from '../core/zone.service';
import { ZonedPipe, errorText } from '../core/util';

/** Booking history for customers, incoming appointments for providers. */
@Component({
  imports: [ZonedPipe],
  template: `
    <h2>Bookings</h2>
    <button [class.selected]="scope === 'upcoming'" (click)="load('upcoming')">Upcoming</button>
    <button [class.selected]="scope === 'past'" (click)="load('past')">Past</button>
    @if (isCustomer) { <p>You can cancel or reschedule up to {{ zone.cutoffHours }} hours before the appointment.</p> }
    @if (error) { <p class="error">{{ error }}</p> }

    @for (b of bookings; track b.id) {
      <div class="card">
        <strong>{{ b.serviceName }}</strong> · {{ b.start | zoned }} · <em>{{ b.status }}</em>
        <div>{{ isCustomer ? 'With ' + b.providerName : 'Customer: ' + b.customerName }}</div>
        <button class="secondary" (click)="details(b)">Details</button>
        @if (detail?.id === b.id) {
          <p>Booking #{{ detail!.id }} · ends {{ detail!.end | zoned }} · ₹{{ detail!.price }}<br>
             Notes: {{ detail!.notes || 'none' }}</p>
        }
        @if (!isCustomer && b.status === 'PENDING') { <button (click)="change(b, 'CONFIRMED')">Confirm</button> }
        @if (!isCustomer && b.status === 'CONFIRMED') { <button (click)="change(b, 'COMPLETED')">Complete</button> }
        @if (b.status === 'PENDING' || b.status === 'CONFIRMED') {
          @if (isCustomer) { <button (click)="reschedule(b)">Reschedule</button> }
          <button class="danger" (click)="change(b, 'CANCELLED')">Cancel</button>
        }
      </div>
    } @empty { <p>No {{ scope }} bookings.</p> }

    @if (waitlist.length) {
      <h3>Waitlist</h3>
      @for (w of waitlist; track w.id) {
        <div class="card">
          {{ w.serviceName }} with {{ w.providerName }} · {{ w.start | zoned }} ·
          <strong>{{ w.slotOpen ? 'Slot has opened. Book it now!' : 'Waiting' }}</strong>
        </div>
      }
    }
  `,
})
export class BookingsPage {
  private api = inject(ApiService);
  private router = inject(Router);
  zone = inject(ZoneService);
  isCustomer = inject(AuthService).session?.role === 'CUSTOMER';

  scope = 'upcoming';
  bookings: Booking[] = [];
  waitlist: WaitlistItem[] = [];
  detail?: Booking;
  error = '';

  constructor() {
    this.load('upcoming');
    if (this.isCustomer) this.api.myWaitlist().subscribe(w => (this.waitlist = w));
  }

  load(scope: string) {
    this.scope = scope;
    this.api.myBookings(scope).subscribe({
      next: b => (this.bookings = b),
      error: e => (this.error = errorText(e)),
    });
  }

  details(b: Booking) {
    this.api.booking(b.id).subscribe(d => (this.detail = d));
  }

  change(b: Booking, status: Status) {
    this.error = '';
    this.api.setStatus(b.id, status).subscribe({
      next: () => this.load(this.scope),
      error: e => (this.error = errorText(e)),
    });
  }

  reschedule(b: Booking) {
    this.router.navigate(['/providers', b.providerId], { queryParams: { serviceId: b.serviceId, reschedule: b.id } });
  }
}
