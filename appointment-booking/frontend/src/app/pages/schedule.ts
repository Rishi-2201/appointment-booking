import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Schedule, TimeRange } from '../core/models';
import { errorText } from '../core/util';

/** Weekly working hours, breaks and days off. */
@Component({
  imports: [FormsModule],
  template: `
    <h2>My schedule</h2>
    @if (schedule) {
      @for (section of sections; track section.key) {
        <div class="card">
          <h3>{{ section.title }}</h3>
          @for (r of schedule[section.key]; track r; let i = $index) {
            <div>
              <select [(ngModel)]="r.dayOfWeek">
                @for (d of days; track d) { <option [value]="d">{{ d }}</option> }
              </select>
              <input type="time" [(ngModel)]="r.startTime"> to
              <input type="time" [(ngModel)]="r.endTime">
              <button class="danger" (click)="schedule[section.key].splice(i, 1)">Remove</button>
            </div>
          }
          <button class="secondary" (click)="add(schedule[section.key])">Add</button>
        </div>
      }
      <div class="card">
        <h3>Unavailable dates</h3>
        @for (d of schedule.unavailableDates; track d; let i = $index) {
          <div>{{ d }} <button class="danger" (click)="schedule.unavailableDates.splice(i, 1)">Remove</button></div>
        }
        <input type="date" [(ngModel)]="newDate">
        <button class="secondary" (click)="addDate()">Add date</button>
      </div>
      <button (click)="save()">Save schedule</button>
    }
    @if (message) { <p class="ok">{{ message }}</p> }
    @if (error) { <p class="error">{{ error }}</p> }
  `,
})
export class SchedulePage {
  private api = inject(ApiService);
  private providerId = inject(AuthService).session!.providerId!;

  readonly days = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
  readonly sections = [
    { key: 'workingHours' as const, title: 'Working hours' },
    { key: 'breaks' as const, title: 'Breaks' },
  ];
  schedule?: Schedule;
  newDate = '';
  message = '';
  error = '';

  constructor() {
    this.api.schedule(this.providerId).subscribe({
      next: s => (this.schedule = s),
      error: e => (this.error = errorText(e)),
    });
  }

  add(list: TimeRange[]) {
    list.push({ dayOfWeek: 'MONDAY', startTime: '09:00', endTime: '17:00' });
  }

  addDate() {
    if (this.newDate && !this.schedule!.unavailableDates.includes(this.newDate)) {
      this.schedule!.unavailableDates.push(this.newDate);
    }
  }

  save() {
    this.message = this.error = '';
    this.api.saveSchedule(this.providerId, this.schedule!).subscribe({
      next: () => (this.message = 'Schedule saved'),
      error: e => (this.error = errorText(e)),
    });
  }
}
