import { Routes } from '@angular/router';
import { roles } from './core/guards';
import { AdminPage } from './pages/admin';
import { BookingsPage } from './pages/bookings';
import { LoginPage } from './pages/login';
import { ProviderProfilePage } from './pages/provider-profile';
import { ProvidersPage } from './pages/providers';
import { SchedulePage } from './pages/schedule';
import { ServicesPage } from './pages/services';

export const routes: Routes = [
  { path: 'login', component: LoginPage },
  { path: 'services', component: ServicesPage },
  { path: 'providers', component: ProvidersPage },
  { path: 'providers/:id', component: ProviderProfilePage },
  { path: 'bookings', component: BookingsPage, canActivate: [roles('CUSTOMER', 'PROVIDER')] },
  { path: 'schedule', component: SchedulePage, canActivate: [roles('PROVIDER')] },
  { path: 'admin', component: AdminPage, canActivate: [roles('ADMIN')] },
  { path: '**', redirectTo: 'services' },
];
