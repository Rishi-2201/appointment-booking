import { Component, Input, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Provider } from '../core/models';
import { errorText } from '../core/util';

@Component({
  imports: [FormsModule, RouterLink],
  template: `
    <h2>Providers</h2>
    <input placeholder="Search by name or title" [(ngModel)]="q" (ngModelChange)="load()">
    @if (error) { <p class="error">{{ error }}</p> }
    <div class="grid">
      @for (p of providers; track p.id) {
        <div class="card">
          <h3>{{ p.name }}</h3>
          <p>{{ p.title }}</p>
          <p>@for (s of p.services; track s.id; let last = $last) { {{ s.name }}{{ last ? '' : ', ' }} }</p>
          <a [routerLink]="['/providers', p.id]" [queryParams]="{ serviceId: serviceId }">View profile and book</a>
        </div>
      } @empty { <p>No providers found.</p> }
    </div>
  `,
})
export class ProvidersPage implements OnInit {
  private api = inject(ApiService);
  @Input() serviceId?: string;
  providers: Provider[] = [];
  q = '';
  error = '';

  ngOnInit() { this.load(); }

  load() {
    this.api.providers(this.q, Number(this.serviceId) || undefined).subscribe({
      next: p => (this.providers = p),
      error: e => (this.error = errorText(e)),
    });
  }
}
