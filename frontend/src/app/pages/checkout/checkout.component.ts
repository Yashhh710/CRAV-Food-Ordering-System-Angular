import { AfterViewInit, Component, ElementRef, ViewEncapsulation, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { CartService, money } from '../../core/cart.service';
import { AuthService } from '../../core/auth.service';
import { CheckoutService } from '../../core/checkout.service';
import { BtnIconsComponent } from '../../shared/btn-icons.component';
import { CartEmptyComponent, CouponBoxComponent, MiniCartComponent, SummaryRowsComponent } from '../../shared/mini-cart.component';

@Component({
  selector: 'app-page-checkout',
  imports: [RouterLink, MiniCartComponent, BtnIconsComponent, CartEmptyComponent, CouponBoxComponent, SummaryRowsComponent],
  templateUrl: './checkout.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class CheckoutComponent extends TemplatePage implements AfterViewInit {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
  readonly auth = inject(AuthService);
  private readonly checkout = inject(CheckoutService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly t = this.cart.totals;
  readonly method = this.checkout.payMethod;
  readonly error = signal('');
  readonly empty = computed(() => !this.t().cart.length && !this.checkout.done());
  readonly label = computed(() => {
    const m = this.method(), total = this.t().total;
    return m === 'qr' ? 'Generate Demo QR (' + money(total) + ')' : m === 'cod' ? 'Place Order' : 'Pay ' + money(total);
  });
  m = money;

  override ngAfterViewInit(): void {
    super.ngAfterViewInit();
    this.checkout.done.set(false);
    this.prefill();
  }

  private form(): HTMLFormElement { return this.host.nativeElement.querySelector('#checkout-form') as HTMLFormElement; }

  /** Pre-fill the shipping fields for a signed-in customer (name, email, default saved address). */
  private prefill() {
    if (!this.auth.isLoggedIn()) return;
    const user = this.auth.getUser();
    if (!user) return;
    const form = this.form();
    const setVal = (name: string, val?: string) => {
      const el = form.querySelector('[name="' + name + '"]') as HTMLInputElement | null;
      if (el && val && !el.value) el.value = val;
    };
    setVal('f-name', user.firstName); setVal('l-name', user.lastName); setVal('email', user.email); setVal('phone', user.phone);
    this.auth.fetchProfile().then((res: any) => {
      if (res && res.addresses && res.addresses.length) {
        const def = res.addresses.find((a: any) => a.isDefault) || res.addresses[0];
        if (def) { setVal('address', def.address); setVal('address2', def.address2); setVal('state', def.state); setVal('zipcode', def.zipcode); }
      }
    }).catch(() => {});
  }

  fmtCard(e: Event) {
    const el = e.target as HTMLInputElement;
    el.value = el.value.replace(/\D/g, '').slice(0, 16).replace(/(.{4})/g, '$1 ').trim();
  }
  fmtExp(e: Event) {
    const el = e.target as HTMLInputElement;
    const d = el.value.replace(/\D/g, '').slice(0, 4);
    el.value = d.length > 2 ? d.slice(0, 2) + '/' + d.slice(2) : d;
  }

  submit(e: Event) {
    e.preventDefault();
    const form = this.form();
    const fv = (n: string) => { const el = form.querySelector('[name="' + n + '"]') as HTMLInputElement | null; return el ? el.value.trim() : ''; };
    const el = (n: string) => form.querySelector('[name="' + n + '"]') as HTMLElement | null;
    const byId = (id: string) => form.querySelector('#' + id) as HTMLInputElement;
    const fail = (msg: string, target?: HTMLElement | null) => { this.error.set(msg); if (target) target.focus(); };
    this.error.set('');
    const t = this.t();
    if (!t.cart.length) return fail('Your cart is empty.');
    const f = { firstName: fv('f-name'), lastName: fv('l-name'), email: fv('email'), phone: fv('phone'), address: fv('address'),
      address2: fv('address2'), state: fv('state'), zip: fv('zipcode'), note: fv('noe') };
    if (!f.firstName) return fail('Please enter your first name.', el('f-name'));
    if (f.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(f.email)) return fail('Please enter a valid email.', el('email'));
    if (!f.address) return fail('Please enter your delivery address.', el('address'));
    if (!f.state) return fail('Please enter your state.', el('state'));
    if (!/^\d{6}$/.test(f.zip)) return fail('Please enter a valid 6-digit PIN code.', el('zipcode'));

    const method = this.method();
    if (method === 'qr') { this.checkout.startQr(t, f); return; }
    let label: string, paid: boolean;
    if (method === 'upi') {
      if (!/^[\w.\-]{2,}@[a-zA-Z]{2,}$/.test(byId('pay-upi').value.trim())) return fail('Please enter a valid UPI ID (e.g. name@upi).', byId('pay-upi'));
      label = 'UPI'; paid = true;
    } else if (method === 'card') {
      const digits = byId('pay-card').value.replace(/\D/g, '');
      if (digits.length !== 16) return fail('Please enter a valid 16-digit card number.', byId('pay-card'));
      const m = /^(\d{2})\/(\d{2})$/.exec(byId('pay-exp').value);
      if (!m || +m[1] < 1 || +m[1] > 12) return fail('Please enter a valid expiry date (MM/YY).', byId('pay-exp'));
      if (!/^\d{3}$/.test(byId('pay-cvv').value)) return fail('Please enter a valid 3-digit CVV.', byId('pay-cvv'));
      label = 'Card \u2022\u2022\u2022\u2022 ' + digits.slice(-4); paid = true;
    } else { label = 'Cash on Delivery'; paid = false; }
    this.checkout.placeOrder(t, f, label, paid);
  }
}
