import { Component, ElementRef, OnInit, ViewEncapsulation, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { AuthService } from '../../core/auth.service';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import { UiState } from '../../core/ui-state.service';
import { MiniCartComponent } from '../../shared/mini-cart.component';

@Component({
  selector: 'app-page-dashboard',
  imports: [RouterLink, MiniCartComponent],
  templateUrl: './dashboard.component.html',
  styles: ["\n        .dash-card {\n            background: #fff;\n            border-radius: 16px;\n            padding: 32px;\n            box-shadow: 0 10px 40px rgba(0,0,0,0.06);\n            margin-bottom: 30px;\n        }\n        .dash-nav-btn {\n            display: flex;\n            align-items: center;\n            gap: 12px;\n            width: 100%;\n            padding: 14px 18px;\n            border: 1px solid #eee;\n            border-radius: 10px;\n            background: #fff;\n            color: #333;\n            font-weight: 600;\n            text-align: left;\n            margin-bottom: 10px;\n            transition: all 0.2s;\n        }\n        .dash-nav-btn:hover, .dash-nav-btn.active {\n            background: #D90019;\n            color: #fff;\n            border-color: #D90019;\n        }\n        .dash-tab-pane { display: none; }\n        .dash-tab-pane.active { display: block; }\n        .address-box {\n            border: 1px solid #e2e8f0;\n            border-radius: 12px;\n            padding: 20px;\n            margin-bottom: 20px;\n            position: relative;\n        }\n        .address-box.is-default {\n            border-color: #D90019;\n            background: #fffafa;\n        }\n        .badge-default {\n            background: #D90019;\n            color: #fff;\n            font-size: 11px;\n            padding: 4px 10px;\n            border-radius: 20px;\n            font-weight: bold;\n        }\n        .order-history-item {\n            border: 1px solid #eee;\n            border-radius: 12px;\n            padding: 20px;\n            margin-bottom: 16px;\n        }\n        .ticket-modal-card {\n            background: #fff;\n            border-radius: 20px;\n            padding: 32px;\n            max-width: 480px;\n            width: 100%;\n            border-top: 6px solid #D90019;\n            text-align: center;\n        }\n    ", "\n        :root {\n            --crav-red: #D90019;\n            --crav-burgundy: #8F1420;\n            --crav-cream: #FFF9E9;\n            --crav-gold: #F5B900;\n            --crav-ink: #171717;\n            --crav-muted: #77716c;\n            --crav-line: #eee7df;\n            --crav-surface: #ffffff;\n            --crav-shadow: 0 18px 55px rgba(40, 24, 18, .075);\n        }\n\n        body {\n            background: #faf8f5;\n            color: var(--crav-ink);\n            font-family: inherit;\n        }\n\n        .page-content {\n            background:\n                radial-gradient(circle at 8% 3%, rgba(245,185,0,.10), transparent 25rem),\n                radial-gradient(circle at 95% 12%, rgba(217,0,25,.055), transparent 27rem),\n                #faf8f5 !important;\n            min-height: 85vh !important;\n            padding-top: 58px !important;\n            padding-bottom: 72px !important;\n        }\n\n        .page-content > .container {\n            max-width: 1240px;\n        }\n\n        .dash-card {\n            background: rgba(255,255,255,.94);\n            border: 1px solid rgba(235,226,216,.9);\n            border-radius: 22px;\n            padding: 30px;\n            box-shadow: var(--crav-shadow);\n            margin-bottom: 22px;\n            backdrop-filter: blur(14px);\n            -webkit-backdrop-filter: blur(14px);\n        }\n\n        .col-lg-3 > .dash-card:first-child {\n            padding: 30px 22px;\n            background: linear-gradient(145deg, #fff 0%, #fffaf0 100%);\n        }\n\n        #dash-user-name {\n            color: var(--crav-ink);\n            font-size: 20px;\n            font-weight: 800;\n            letter-spacing: -.35px;\n            margin-top: 4px;\n        }\n\n        #dash-user-email {\n            color: var(--crav-muted) !important;\n            overflow-wrap: anywhere;\n            margin-bottom: 14px;\n        }\n\n        #dash-verified-badge {\n            display: inline-flex;\n            align-items: center;\n            gap: 6px;\n            padding: 7px 12px;\n            border-radius: 30px;\n            background: #eaf8ef !important;\n            color: #168044 !important;\n            font-size: 11px;\n            font-weight: 800;\n            letter-spacing: .35px;\n        }\n\n        .dash-nav-btn {\n            display: flex;\n            align-items: center;\n            gap: 13px;\n            width: 100%;\n            min-height: 49px;\n            padding: 13px 15px;\n            border: 1px solid transparent;\n            border-radius: 12px;\n            background: transparent;\n            color: #514b47;\n            font-size: 14px;\n            font-weight: 700;\n            text-align: left;\n            margin-bottom: 6px;\n            transition: background .2s ease, color .2s ease, transform .2s ease, border-color .2s ease;\n        }\n\n        .dash-nav-btn i {\n            width: 19px;\n            text-align: center;\n            color: #9b918a;\n            transition: color .2s ease;\n        }\n\n        .dash-nav-btn:hover {\n            background: #fff5f2;\n            border-color: #f6d8d6;\n            color: var(--crav-red);\n            transform: translateX(2px);\n        }\n\n        .dash-nav-btn:hover i { color: var(--crav-red); }\n\n        .dash-nav-btn.active {\n            background: linear-gradient(110deg, var(--crav-red), #b90018);\n            color: #fff;\n            border-color: var(--crav-red);\n            box-shadow: 0 8px 20px rgba(217,0,25,.18);\n        }\n\n        .dash-nav-btn.active i { color: #fff; }\n\n        .dash-nav-btn#dash-logout-btn {\n            margin-top: 12px;\n            border-top: 1px solid var(--crav-line);\n            border-radius: 0 0 12px 12px;\n            padding-top: 17px;\n            color: #c62828;\n        }\n\n        .dash-nav-btn#dash-logout-btn:hover {\n            background: #fff0f0;\n            border-color: #f4d1d1;\n            color: #a91616;\n        }\n\n        .dash-tab-pane { display: none; animation: cravPaneIn .28s ease both; }\n        .dash-tab-pane.active { display: block; }\n\n        @keyframes cravPaneIn {\n            from { opacity: 0; transform: translateY(8px); }\n            to { opacity: 1; transform: translateY(0); }\n        }\n\n        .dash-tab-pane h4 {\n            color: var(--crav-ink) !important;\n            font-size: clamp(21px, 2vw, 26px);\n            font-weight: 850;\n            letter-spacing: -.65px;\n            padding-bottom: 15px;\n            border-bottom: 1px solid var(--crav-line);\n        }\n\n        .dash-tab-pane h5, .dash-tab-pane h6 {\n            color: var(--crav-ink);\n            font-weight: 800;\n        }\n\n        .form-label, .dash-tab-pane label {\n            display: inline-block;\n            color: #39332f;\n            font-size: 13px;\n            font-weight: 750;\n            margin-bottom: 8px;\n        }\n\n        .form-control {\n            min-height: 48px;\n            padding: 11px 14px;\n            border: 1px solid #e8e1da;\n            border-radius: 11px;\n            background: #fff;\n            color: var(--crav-ink);\n            font-size: 14px;\n            box-shadow: none;\n            transition: border-color .2s ease, box-shadow .2s ease, background .2s ease;\n        }\n\n        .form-control:focus {\n            border-color: rgba(217,0,25,.55);\n            box-shadow: 0 0 0 4px rgba(217,0,25,.08);\n            background: #fff;\n        }\n\n        .form-control:disabled {\n            background: #f6f3ef;\n            color: #817a73;\n            cursor: not-allowed;\n        }\n\n        .dash-card .cus-btn,\n        .dash-card button.cus-btn {\n            min-height: 44px;\n            border-radius: 11px;\n            padding: 11px 20px;\n            font-size: 13px;\n            font-weight: 800;\n            letter-spacing: .15px;\n            transition: transform .2s ease, box-shadow .2s ease, background .2s ease;\n        }\n\n        .dash-card .cus-btn:hover {\n            transform: translateY(-2px);\n            box-shadow: 0 9px 20px rgba(217,0,25,.15);\n        }\n\n        .dash-card .cus-btn.dark {\n            background: var(--crav-ink);\n            border-color: var(--crav-ink);\n            color: #fff;\n        }\n\n        .dash-card .cus-btn.dark:hover {\n            background: var(--crav-red);\n            border-color: var(--crav-red);\n        }\n\n        .dash-card .cus-btn.primary {\n            background: var(--crav-red);\n            border-color: var(--crav-red);\n            color: #fff;\n        }\n\n        .dash-card .cus-btn.outline {\n            border: 1px solid #e8c5c3;\n            color: var(--crav-red);\n            background: #fff;\n        }\n\n        .dash-card .cus-btn.outline:hover {\n            background: var(--crav-red);\n            color: #fff;\n        }\n\n        .address-box, .order-history-item {\n            border: 1px solid var(--crav-line);\n            border-radius: 16px;\n            padding: 20px;\n            margin-bottom: 14px;\n            background: #fff;\n            transition: border-color .2s ease, box-shadow .2s ease, transform .2s ease;\n        }\n\n        .address-box:hover, .order-history-item:hover {\n            border-color: #efc7c7;\n            box-shadow: 0 10px 28px rgba(40,24,18,.055);\n            transform: translateY(-1px);\n        }\n\n        .address-box.is-default {\n            border-color: rgba(217,0,25,.4);\n            background: linear-gradient(120deg, #fffafa, #fff);\n        }\n\n        .badge-default {\n            background: var(--crav-red);\n            color: #fff;\n            font-size: 10px;\n            padding: 5px 10px;\n            border-radius: 20px;\n            font-weight: 850;\n            letter-spacing: .5px;\n        }\n\n        #add-addr-card {\n            border: 1px solid #f0d5d1 !important;\n            border-radius: 16px !important;\n            background: #fffaf8 !important;\n        }\n\n        #add-addr-card input[type=\"checkbox\"] {\n            accent-color: var(--crav-red);\n            width: 16px;\n            height: 16px;\n            vertical-align: middle;\n            margin-right: 6px;\n        }\n\n        .order-history-item .badge,\n        .dash-tab-pane .badge {\n            border-radius: 30px;\n            font-size: 11px;\n            font-weight: 800;\n            letter-spacing: .25px;\n        }\n\n        .dash-tab-pane .btn-outline-primary {\n            color: var(--crav-red);\n            border-color: #e6b9b9;\n        }\n\n        .dash-tab-pane .btn-outline-primary:hover {\n            background: var(--crav-red);\n            border-color: var(--crav-red);\n            color: #fff;\n        }\n\n        .dash-tab-pane .btn-outline-danger {\n            border-radius: 9px;\n        }\n\n        .dash-tab-pane a.color-primary {\n            color: var(--crav-red) !important;\n            font-weight: 750;\n        }\n\n        #prof-status, #pass-status {\n            border: 0;\n            border-radius: 10px;\n            font-size: 13px;\n        }\n\n        #cc-overlay {\n            position: fixed;\n            inset: 0;\n            z-index: 99999;\n            display: none;\n            align-items: center;\n            justify-content: center;\n            padding: 20px;\n            background: rgba(15,12,10,.66);\n            backdrop-filter: blur(8px);\n            -webkit-backdrop-filter: blur(8px);\n        }\n\n        #cc-overlay.show { display: flex; }\n\n        .ticket-modal-card {\n            background: #fff;\n            border: 1px solid rgba(255,255,255,.5);\n            border-radius: 22px;\n            padding: 30px;\n            max-width: 480px;\n            width: 100%;\n            max-height: 90vh;\n            overflow-y: auto;\n            border-top: 5px solid var(--crav-red);\n            box-shadow: 0 25px 80px rgba(0,0,0,.25);\n            text-align: center;\n        }\n\n        .footer-main {\n            background: #111 !important;\n            border-top: 3px solid var(--crav-red);\n        }\n\n        .footer-main p {\n            color: rgba(255,255,255,.75);\n            font-size: 13px;\n            letter-spacing: .2px;\n        }\n\n        @media (max-width: 991px) {\n            .page-content { padding-top: 38px !important; }\n            .dash-card { padding: 24px; }\n            .col-lg-3 > .dash-card:nth-child(2) {\n                display: grid;\n                grid-template-columns: repeat(2, minmax(0, 1fr));\n                gap: 7px;\n            }\n            .dash-nav-btn { margin: 0; font-size: 12px; padding: 12px 10px; }\n            .dash-nav-btn#dash-logout-btn { margin-top: 0; border-top: 0; }\n        }\n\n        @media (max-width: 575px) {\n            .page-content { padding: 28px 0 45px !important; }\n            .dash-card { padding: 20px 16px; border-radius: 17px; }\n            .col-lg-3 > .dash-card:nth-child(2) { grid-template-columns: 1fr 1fr; }\n            .dash-nav-btn { gap: 8px; font-size: 11px; min-height: 46px; }\n            .dash-tab-pane h4 { font-size: 20px; }\n            .dash-tab-pane .d-flex.justify-content-between {\n                gap: 12px;\n                flex-wrap: wrap;\n            }\n            .dash-tab-pane .d-flex.justify-content-between > * { max-width: 100%; }\n            .address-box, .order-history-item { padding: 15px; }\n            .ticket-modal-card { padding: 22px 17px; }\n            .dash-card .cus-btn { padding: 10px 14px; }\n        }\n\n        @media print {\n            body * { visibility: hidden !important; }\n            #cc-overlay, #cc-overlay * { visibility: visible !important; }\n            #cc-overlay {\n                display: flex !important;\n                position: absolute;\n                inset: 0;\n                background: #fff;\n                padding: 0;\n            }\n            .ticket-modal-card {\n                box-shadow: none;\n                border: 1px solid #ddd;\n                max-height: none;\n                overflow: visible;\n            }\n            .ticket-modal-card button { display: none !important; }\n        }\n    "],
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class DashboardComponent extends TemplatePage implements OnInit {
  protected override readonly cartRuntime = true;
  readonly auth = inject(AuthService);
  readonly cart = inject(CartService);
  private readonly api = inject(ApiService);
  private readonly ui = inject(UiState);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly addresses = signal<any[] | null>(null);
  readonly orders = signal<any[] | null>(null);
  readonly reservations = signal<any[] | null>(null);

  ngOnInit() {
    if (!this.auth.isLoggedIn()) this.router.navigate(['/login.html'], { queryParams: { redirect: 'dashboard.html' } });
  }

  enc(v: string) { return encodeURIComponent(v); }
  when(d: string) { return new Date(d).toLocaleString(); }
  itemsLine(o: any) { return o.items ? o.items.map((i: any) => i.name + ' (' + i.qty + ')').join(', ') : ''; }
  ticket(r: any) { this.ui.showOverlay({ kind: 'digital-ticket', r }); }

  private token() { return this.auth.getToken(); }
  loadAddresses() { this.api.get('/api/user/addresses', this.token()).then(res => this.addresses.set(res.addresses || [])); }
  loadOrders() { this.api.get('/api/orders/my-orders', this.token()).then(res => this.orders.set(res.orders || [])); }
  loadReservations() { this.api.get('/api/reservations/my-reservations', this.token()).then(res => this.reservations.set(res.reservations || [])); }
  deleteAddress(id: string) {
    if (!confirm('Remove this saved address?')) return;
    this.api.delete('/api/user/addresses/' + id, this.token()).then(() => this.loadAddresses());
  }
  setDefault(id: string) { this.api.put('/api/user/addresses/' + id + '/default', undefined, this.token()).then(() => this.loadAddresses()); }

  override ngAfterViewInit(): void {
    super.ngAfterViewInit();
    if (!this.auth.isLoggedIn()) return;
    const root = this.host.nativeElement;
    const $id = <T extends HTMLElement = HTMLInputElement>(id: string) => root.querySelector('#' + id) as T;
    const user: any = this.auth.getUser();
    const token = this.token();
    const fullName = () => ((user.firstName || '') + ' ' + (user.lastName || '')).trim();

    $id('dash-user-name').textContent = fullName();
    $id('dash-user-email').textContent = user.email;
    $id('prof-fname').value = user.firstName || '';
    $id('prof-lname').value = user.lastName || '';
    $id('prof-email').value = user.email || '';

    // Tab navigation
    const tabBtns = root.querySelectorAll<HTMLElement>('.dash-nav-btn[data-tab]');
    const tabPanes = root.querySelectorAll<HTMLElement>('.dash-tab-pane');
    tabBtns.forEach(btn => btn.addEventListener('click', () => {
      const target = btn.getAttribute('data-tab')!;
      tabBtns.forEach(b => b.classList.remove('active'));
      tabPanes.forEach(p => p.classList.remove('active'));
      btn.classList.add('active');
      const pane = $id(target);
      if (pane) pane.classList.add('active');
      if (target === 'tab-addresses') this.loadAddresses();
      if (target === 'tab-orders') this.loadOrders();
      if (target === 'tab-reservations') this.loadReservations();
    }));

    $id('dash-logout-btn').addEventListener('click', () => this.auth.logout());

    // Update profile
    $id<HTMLFormElement>('profile-form').addEventListener('submit', async e => {
      e.preventDefault();
      const status = $id('prof-status');
      status.style.display = 'block'; status.className = 'alert alert-info py-2'; status.textContent = 'Saving changes...';
      try {
        const res = await this.api.put('/api/user/profile', { firstName: $id('prof-fname').value, lastName: $id('prof-lname').value }, token);
        if (res.success) {
          status.className = 'alert alert-success py-2'; status.textContent = 'Profile successfully updated!';
          user.firstName = res.user.firstName; user.lastName = res.user.lastName; user.phone = res.user.phone;
          this.auth.setSession(token, null, user);
          $id('dash-user-name').textContent = fullName();
        } else { status.className = 'alert alert-danger py-2'; status.textContent = res.message || 'Error updating profile.'; }
      } catch { status.className = 'alert alert-danger py-2'; status.textContent = 'Server error.'; }
    });

    // Change password
    $id<HTMLFormElement>('password-form').addEventListener('submit', async e => {
      e.preventDefault();
      const status = $id('pass-status');
      status.style.display = 'block'; status.className = 'alert alert-info py-2'; status.textContent = 'Updating password...';
      const res = await this.api.post('/api/user/change-password', { currentPassword: $id('pass-current').value, newPassword: $id('pass-new').value }, token);
      if (res.success) {
        status.className = 'alert alert-success py-2'; status.textContent = 'Password changed successfully!';
        $id<HTMLFormElement>('password-form').reset();
      } else { status.className = 'alert alert-danger py-2'; status.textContent = res.message || 'Error changing password.'; }
    });

    // Addresses
    const addCard = $id<HTMLElement>('add-addr-card');
    $id('btn-show-add-addr').addEventListener('click', () => { addCard.style.display = addCard.style.display === 'none' ? 'block' : 'none'; });
    $id('btn-cancel-addr').addEventListener('click', () => { addCard.style.display = 'none'; });
    $id<HTMLFormElement>('new-address-form').addEventListener('submit', async e => {
      e.preventDefault();
      const res = await this.api.post('/api/user/addresses', {
        address: $id('addr-line1').value, address2: $id('addr-line2').value, state: $id('addr-state').value,
        zipcode: $id('addr-zip').value, isDefault: $id('addr-default').checked
      }, token);
      if (res.success) { addCard.style.display = 'none'; $id<HTMLFormElement>('new-address-form').reset(); this.loadAddresses(); }
      else alert(res.message || 'Error adding address');
    });
  }
}
