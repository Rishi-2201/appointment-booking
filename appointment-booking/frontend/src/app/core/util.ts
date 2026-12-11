import { HttpErrorResponse } from '@angular/common/http';
import { Pipe, PipeTransform, inject } from '@angular/core';
import { ZoneService } from './zone.service';

export function errorText(e: HttpErrorResponse): string {
  return e.error?.message ?? 'Something went wrong. Is the backend running?';
}

/** Calendar date as yyyy-MM-dd (toISOString would shift the day in some timezones). */
export function isoDate(d: Date): string {
  const two = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${two(d.getMonth() + 1)}-${two(d.getDate())}`;
}

/** Shows a UTC timestamp in the business timezone. */
@Pipe({ name: 'zoned', pure: false })
export class ZonedPipe implements PipeTransform {
  private zone = inject(ZoneService);

  transform(value: string, style: 'time' | 'datetime' = 'datetime'): string {
    return new Intl.DateTimeFormat('en-IN', {
      timeZone: this.zone.zone,
      timeStyle: 'short',
      ...(style === 'datetime' ? { dateStyle: 'medium' } : {}),
    }).format(new Date(value));
  }
}
