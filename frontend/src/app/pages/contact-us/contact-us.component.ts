import { Component, ElementRef, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { AuthService } from '../../core/auth.service';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import { UiState } from '../../core/ui-state.service';
import { MiniCartComponent } from '../../shared/mini-cart.component';

@Component({
  selector: 'app-page-contact-us',
  imports: [RouterLink, MiniCartComponent],
  templateUrl: './contact-us.component.html',
  styles: ["\n        .crav-contact-intro {\n            max-width: 720px;\n            margin: 0 auto 48px;\n            text-align: center;\n        }\n\n        .crav-contact-intro p {\n            max-width: 620px;\n            margin: 16px auto 0;\n        }\n\n        .crav-contact-form {\n            padding: 40px;\n            border-radius: 18px;\n            background: #fff;\n            box-shadow: 0 10px 45px rgba(0,0,0,.07);\n        }\n\n        .crav-contact-form .form-group {\n            margin-bottom: 24px;\n        }\n\n        .crav-contact-form input,\n        .crav-contact-form textarea,\n        .crav-contact-form select {\n            width: 100%;\n        }\n\n        .crav-contact-form textarea {\n            min-height: 150px;\n            resize: vertical;\n        }\n\n        .crav-contact-form .form-status {\n            display: none;\n            margin-top: 20px;\n            padding: 14px 18px;\n            border-radius: 8px;\n            background: #fff3e5;\n            color: #8f1420;\n        }\n\n        .crav-contact-form .form-status.show {\n            display: block;\n        }\n\n        .crav-reservation-note {\n            margin-top: 20px;\n            opacity: .75;\n        }\n\n        .crav-map-link {\n            display: inline-block;\n            margin-top: 14px;\n            color: #d90019;\n            font-weight: 600;\n        }\n\n        .crav-contact-card {\n            height: 100%;\n        }\n\n        @media(max-width:767px) {\n            .crav-contact-form {\n                padding: 24px 18px;\n            }\n        }\n    "],
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class ContactUsComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly auth = inject(AuthService);
  readonly cart = inject(CartService);
  private readonly api = inject(ApiService);
  private readonly ui = inject(UiState);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  override ngAfterViewInit(): void {
    super.ngAfterViewInit();
    const root = this.host.nativeElement;
    const byId = <T extends HTMLElement>(id: string) => root.querySelector('#' + id) as T;

    // Prevent reservation dates in the past.
    const reservationDate = byId<HTMLInputElement>('reservationDate');
    if (reservationDate) {
      const today = new Date();
      reservationDate.min = new Date(today.getTime() - today.getTimezoneOffset() * 60000).toISOString().split('T')[0];
    }

    // Auto prefill if authenticated
    const resForm = byId<HTMLFormElement>('cravReservationForm');
    if (this.auth.isLoggedIn()) {
      const user = this.auth.getUser();
      if (user && resForm) {
        const el = (n: string) => resForm.elements.namedItem(n) as HTMLInputElement | null;
        if (el('name') && !el('name')!.value) el('name')!.value = ((user.firstName || '') + ' ' + (user.lastName || '')).trim();
        if (el('email') && !el('email')!.value) el('email')!.value = user.email || '';
        if (el('phone') && !el('phone')!.value) el('phone')!.value = user.phone || '';
      }
    }

    // Real table reservation submission
    resForm.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (!resForm.reportValidity()) return;
      const statusEl = byId('reservationStatus');
      statusEl.className = 'form-status show';
      statusEl.style.color = '#080808';
      statusEl.style.background = '#fff3cd';
      statusEl.textContent = 'Checking table availability and confirming your booking...';
      const f = (n: string) => (resForm.elements.namedItem(n) as HTMLInputElement | null);
      const formData = {
        name: f('name')!.value.trim(), phone: f('phone') ? f('phone')!.value.trim() : '', email: f('email')!.value.trim(),
        guests: f('guests')!.value, date: f('date')!.value, time: f('time')!.value,
        message: f('message') ? f('message')!.value.trim() : ''
      };
      try {
        const data = await this.api.post('/api/reservations/create', formData, this.auth.getToken());
        if (data.success && data.reservation) {
          statusEl.style.color = '#155724';
          statusEl.style.background = '#d4edda';
          statusEl.textContent = 'Reservation Confirmed! Generating your digital ticket...';
          resForm.reset();
          this.ui.showOverlay({ kind: 'reservation-ticket', r: data.reservation });
        } else {
          statusEl.style.color = '#721c24';
          statusEl.style.background = '#f8d7da';
          statusEl.textContent = data.message || 'Could not reserve table. Please try another time.';
        }
      } catch {
        statusEl.style.color = '#721c24';
        statusEl.style.background = '#f8d7da';
        statusEl.textContent = 'Server connection error. Please make sure CRAV server is running.';
      }
    });

    // Frontend demonstration only: connect an API/backend to deliver messages.
    const contactForm = byId<HTMLFormElement>('cravContactForm');
    contactForm.addEventListener('submit', (event) => {
      event.preventDefault();
      if (!contactForm.reportValidity()) return;
      byId('contactStatus').classList.add('show');
      contactForm.reset();
    });

    // Newsletter demo feedback.
    const news = byId<HTMLFormElement>('cravNewsletterForm');
    news.addEventListener('submit', (event) => {
      event.preventDefault();
      if (!news.reportValidity()) return;
      alert('Thanks for your interest in CRAV!');
      news.reset();
    });
  }
}
