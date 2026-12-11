import { Component, Input, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Provider, Slot } from '../core/models';
import { ZoneService } from '../core/zone.service';
import { ZonedPipe, errorText, isoDate } from '../core/util';

/** Provider profile + availability calendar + booking form (also used to reschedule). */
@Component({
  imports: [FormsModule, MatDatepickerModule, RouterLink, ZonedPipe],
  template: `
    @if (provider) {
      <div class="card">
        <h2>{{ provider.name }}</h2>
        <p><strong>{{ provider.title }}</strong></p>
        <p>{{ provider.bio }}</p>
      </div>

      <div class="card">
        @if (reschedule) { <h3>Choose a new time</h3> }
        <label>Service
          <select [(ngModel)]="selectedService" (ngModelChange)="loadSlots()" [disabled]="!!reschedule">
            @for (s of provider.services; track s.id) {
              <option [ngValue]="s.id">{{ s.name }} ({{ s.durationMinutes }} min, ₹{{ s.price }})</option>
            }
          </select>
        </label>

        <div class="row">
          <mat-calendar class="calendar" [minDate]="today" [selected]="date" (selectedChange)="pickDate($event!)" />
          <div>
            <p>Times are shown in {{ zone.zone }}</p>
            @for (slot of slots; track slot.start) {
              <button [class.selected]="slot.start === selected?.start" [class.full]="!slot.available"
                      (click)="choose(slot)">
                {{ slot.start | zoned: 'time' }}{{ slot.available ? '' : ' (full)' }}
              </button>
            } @empty { <p>No slots on this date.</p> }

            @if (selected) {
              <div>
                <p>Selected: <strong>{{ selected.start | zoned }}</strong></p>
                @if (!auth.session) {
                  <a routerLink="/login">Log in to book</a>
                } @else if (auth.session.role !== 'CUSTOMER') {
                  <p>Only customers can book.</p>
                } @else if (!selected.available) {
                  <button (click)="waitlist()">Join waitlist</button>
                } @else {
                  @if (!reschedule) {
                    <label>Notes <textarea [(ngModel)]="notes" maxlength="500"></textarea></label>
                  }
                  <button (click)="confirm()" [disabled]="busy">
                    {{ reschedule ? 'Reschedule' : 'Book appointment' }}
                  </button>
                }
              </div>
            }
          </div>
        </div>
        @if (message) { <p class="ok">{{ message }}</p> }
        @if (error) { <p class="error" role="alert">{{ error }}</p> }
      </div>
    } @else if (error) { <p class="error">{{ error }}</p> }
  `,
})
export class ProviderProfilePage implements OnInit {
  private api = inject(ApiService);
  private router = inject(Router);
  auth = inject(AuthService);
  zone = inject(ZoneService);

  @Input() id!: string;          // route parameter
  @Input() serviceId?: string;   // query parameters
  @Input() reschedule?: string;

  provider?: Provider;
  selectedService?: number;
  today = new Date();
  date = new Date();
  slots: Slot[] = [];
  selected?: Slot;
  notes = '';
  message = '';
  error = '';
  busy = false;

  ngOnInit() {
    this.api.provider(Number(this.id)).subscribe({
      next: p => {
        this.provider = p;
        this.selectedService = p.services.find(s => s.id === Number(this.serviceId))?.id ?? p.services[0]?.id;
        this.loadSlots();
      },
      error: e => (this.error = errorText(e)),
    });
  }

  pickDate(d: Date) {
    this.date = d;
    this.message = this.error = '';
    this.loadSlots();
  }

  choose(slot: Slot) {
    this.selected = slot;
    this.message = this.error = '';
  }

  loadSlots() {
    this.selected = undefined;
    this.slots = [];
    if (!this.selectedService) return;
    this.api.slots(Number(this.id), this.selectedService, isoDate(this.date)).subscribe({
      next: s => (this.slots = s),
      error: e => (this.error = errorText(e)),
    });
  }

  confirm() {
    const start = this.selected!.start;
    this.busy = true;
    this.error = '';
    const call = this.reschedule
      ? this.api.reschedule(Number(this.reschedule), start)
      : this.api.book({ providerId: Number(this.id), serviceId: this.selectedService!, start, notes: this.notes });
    call.subscribe({
      next: () => {
        this.busy = false;
        this.router.navigate(['/bookings']);
      },
      error: e => {
        this.busy = false;
        this.error = errorText(e); // e.g. "slot has just been taken"
        this.loadSlots();          // show the up-to-date slots
      },
    });
  }

  waitlist() {
    this.api.joinWaitlist({ providerId: Number(this.id), serviceId: this.selectedService!, start: this.selected!.start })
      .subscribe({
        next: () => (this.message = 'You are on the waitlist. Check the Bookings page to see if the slot opens.'),
        error: e => (this.error = errorText(e)),
      });
  }
}
