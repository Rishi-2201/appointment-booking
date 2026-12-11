import { Injectable, inject } from '@angular/core';
import { ApiService } from './api.service';

@Injectable({ providedIn: 'root' })
export class ZoneService {
  zone = 'Asia/Kolkata';
  cutoffHours = 24;

  constructor() {
    inject(ApiService).config().subscribe(c => {
      this.zone = c.zone;
      this.cutoffHours = c.cutoffHours;
    });
  }
}
