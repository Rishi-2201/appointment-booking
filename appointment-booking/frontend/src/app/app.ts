import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <nav>
      <a routerLink="/services" routerLinkActive="active">Services</a>
      <a routerLink="/providers" routerLinkActive="active">Providers</a>
      @if (auth.session; as s) {
        @if (s.role !== 'ADMIN') { <a routerLink="/bookings" routerLinkActive="active">Bookings</a> }
        @if (s.role === 'PROVIDER') { <a routerLink="/schedule" routerLinkActive="active">My schedule</a> }
        @if (s.role === 'ADMIN') { <a routerLink="/admin" routerLinkActive="active">Admin</a> }
        <span class="spacer"></span>
        <span>{{ s.name }}</span>
        <button class="secondary" (click)="auth.logout()">Log out</button>
      } @else {
        <span class="spacer"></span>
        <a routerLink="/login">Log in</a>
      }
    </nav>
    <main><router-outlet /></main>
  `,
})
export class App {
  auth = inject(AuthService);
}
