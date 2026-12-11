import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Service } from '../core/models';
import { errorText } from '../core/util';

/** Service catalogue. */
@Component({
  imports: [FormsModule, RouterLink],
  template: `
    <h2>Services</h2>
    <input placeholder="Search services" [(ngModel)]="q" (ngModelChange)="load()">
    @if (error) { <p class="error">{{ error }}</p> }
    <div class="grid">
      @for (s of services; track s.id) {
        <div class="card">
          <h3>{{ s.name }}</h3>
          <p>{{ s.description }}</p>
          <p>{{ s.durationMinutes }} min · ₹{{ s.price }}</p>
          <a routerLink="/providers" [queryParams]="{ serviceId: s.id }">Find providers</a>
        </div>
      } @empty { <p>No services found.</p> }
    </div>
  `,
})
export class ServicesPage {
  private api = inject(ApiService);
  services: Service[] = [];
  q = '';
  error = '';

  constructor() { this.load(); }

  load() {
    this.api.services(this.q).subscribe({
      next: s => (this.services = s),
      error: e => (this.error = errorText(e)),
    });
  }
}
