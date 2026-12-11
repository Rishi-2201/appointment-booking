import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorText } from '../core/util';

@Component({
  imports: [FormsModule],
  template: `
    <form class="card" (ngSubmit)="submit()">
      <h2>{{ registering ? 'Create account' : 'Log in' }}</h2>
      @if (registering) { <label>Name <input name="name" [(ngModel)]="name" required></label> }
      <label>Email <input name="email" type="email" [(ngModel)]="email" required></label>
      <label>Password <input name="password" type="password" [(ngModel)]="password" required minlength="8"></label>
      @if (error) { <p class="error">{{ error }}</p> }
      <button type="submit">{{ registering ? 'Sign up' : 'Log in' }}</button>
      <button type="button" class="secondary" (click)="registering = !registering; error = ''">
        {{ registering ? 'I have an account' : 'New customer? Sign up' }}
      </button>
    </form>
  `,
})
export class LoginPage {
  private auth = inject(AuthService);
  private router = inject(Router);
  registering = false;
  name = '';
  email = '';
  password = '';
  error = '';

  submit() {
    this.error = '';
    const call = this.registering
      ? this.auth.register(this.name, this.email, this.password)
      : this.auth.login(this.email, this.password);
    call.subscribe({
      next: s => this.router.navigate([s.role === 'ADMIN' ? '/admin' : s.role === 'PROVIDER' ? '/bookings' : '/services']),
      error: e => (this.error = errorText(e)),
    });
  }
}
