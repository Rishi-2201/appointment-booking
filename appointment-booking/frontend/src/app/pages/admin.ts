import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { Provider, Service, Utilization } from '../core/models';
import { errorText, isoDate } from '../core/util';

const emptyService = (): Partial<Service> => ({ name: '', description: '', durationMinutes: 30, price: 0 });
const emptyProvider = () => ({ name: '', email: '', password: '', title: '', bio: '' });

/** Admin: services, providers, who offers what, and utilization report. */
@Component({
  imports: [FormsModule],
  template: `
    <h2>Admin</h2>
    @if (error) { <p class="error">{{ error }}</p> }

    <div class="card">
      <h3>{{ service.id ? 'Edit service' : 'New service' }}</h3>
      <form (ngSubmit)="saveService()">
        <input name="sname" placeholder="Name" [(ngModel)]="service.name" required>
        <input name="desc" placeholder="Description" [(ngModel)]="service.description">
        <label>Minutes <input name="mins" type="number" min="5" [(ngModel)]="service.durationMinutes"></label>
        <label>Price <input name="price" type="number" min="0" [(ngModel)]="service.price"></label>
        <button type="submit">Save service</button>
        <button type="button" class="secondary" (click)="resetService()">Clear</button>
      </form>
      @for (s of services; track s.id) {
        <div>{{ s.name }} · {{ s.durationMinutes }} min · ₹{{ s.price }}
          <button class="secondary" (click)="edit(s)">Edit</button>
          <button class="danger" (click)="remove(s)">Delete</button>
        </div>
      }
    </div>

    <div class="card">
      <h3>New provider</h3>
      <form (ngSubmit)="createProvider()">
        <input name="pname" placeholder="Name" [(ngModel)]="newProvider.name" required>
        <input name="email" type="email" placeholder="Email" [(ngModel)]="newProvider.email" required>
        <input name="password" type="password" placeholder="Password (8+)" [(ngModel)]="newProvider.password" required>
        <input name="title" placeholder="Title" [(ngModel)]="newProvider.title" required>
        <input name="bio" placeholder="Bio" [(ngModel)]="newProvider.bio">
        <button type="submit">Create provider</button>
      </form>
    </div>

    <div class="card">
      <h3>Services offered by each provider</h3>
      @for (p of providers; track p.id) {
        <div><strong>{{ p.name }}</strong>
          @for (s of services; track s.id) {
            <label style="display:inline-block; margin-left:12px">
              <input type="checkbox" [checked]="offers(p, s)" (change)="toggle(p, s)"> {{ s.name }}
            </label>
          }
        </div>
      }
    </div>

    <div class="card">
      <h3>Provider utilization</h3>
      <input type="date" [(ngModel)]="from"> to <input type="date" [(ngModel)]="to">
      <button (click)="report()">Show</button>
      <div class="scroll">
        @if (rows.length) {
          <table>
            <tr><th>Provider</th><th>Appointments</th><th>Cancelled</th><th>Booked min</th><th>Working min</th><th>Used</th></tr>
            @for (r of rows; track r.providerId) {
              <tr><td>{{ r.providerName }}</td><td>{{ r.appointments }}</td><td>{{ r.cancelled }}</td>
                  <td>{{ r.bookedMinutes }}</td><td>{{ r.workingMinutes }}</td><td>{{ r.utilizationPercent }}%</td></tr>
            }
          </table>
        }
      </div>
    </div>
  `,
})
export class AdminPage {
  private api = inject(ApiService);
  services: Service[] = [];
  providers: Provider[] = [];
  rows: Utilization[] = [];
  service = emptyService();
  newProvider = emptyProvider();
  from = isoDate(new Date());
  to = isoDate(new Date(Date.now() + 30 * 86_400_000));
  error = '';

  private fail = (e: any) => (this.error = errorText(e));

  constructor() { this.load(); }

  load() {
    this.api.services().subscribe({ next: s => (this.services = s), error: this.fail });
    this.api.providers().subscribe({ next: p => (this.providers = p), error: this.fail });
  }

  edit(s: Service) { this.service = { ...s }; }
  resetService() { this.service = emptyService(); }

  saveService() {
    this.error = '';
    this.api.saveService(this.service).subscribe({
      next: () => { this.resetService(); this.load(); },
      error: this.fail,
    });
  }

  remove(s: Service) {
    this.api.deleteService(s.id).subscribe({ next: () => this.load(), error: this.fail });
  }

  createProvider() {
    this.error = '';
    this.api.createProvider(this.newProvider).subscribe({
      next: () => { this.newProvider = emptyProvider(); this.load(); },
      error: this.fail,
    });
  }

  offers(p: Provider, s: Service) { return p.services.some(x => x.id === s.id); }

  toggle(p: Provider, s: Service) {
    const ids = p.services.map(x => x.id).filter(id => id !== s.id);
    if (!this.offers(p, s)) ids.push(s.id);
    this.api.assignServices(p.id, ids).subscribe({ next: () => this.load(), error: this.fail });
  }

  report() {
    this.api.utilization(this.from, this.to).subscribe({ next: r => (this.rows = r), error: this.fail });
  }
}
