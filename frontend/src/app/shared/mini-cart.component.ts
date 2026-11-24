import { Component, ViewEncapsulation, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CartService, COUPONS, FREE_DELIVERY_ABOVE, money } from '../core/cart.service';
import { UiState } from '../core/ui-state.service';
import { BtnIconsComponent } from './btn-icons.component';

const D = { style: 'display: contents' };

/** Quantity stepper used in cart lists (was `qtyBox`). */
@Component({
  selector: 'app-cart-qty', encapsulation: ViewEncapsulation.None, host: D,
  template: `<div class="quantity quantity-wrap cc-qty"><div class="cc-dec" (click)="cart.setQty(id(), qty() - 1)"><i class="fa-solid fa-dash"></i></div><input type="text" class="number" [value]="qty()" maxlength="2" size="1" (change)="onInput($event)"><div class="cc-inc" (click)="cart.setQty(id(), qty() + 1)"><i class="fa-solid fa-plus-large"></i></div></div>`
})
export class CartQtyComponent {
  readonly cart = inject(CartService);
  readonly id = input.required<string>();
  readonly qty = input.required<number>();
  onInput(e: Event) { this.cart.setQty(this.id(), parseInt((e.target as HTMLInputElement).value, 10) || 1); }
}

/** Empty cart message (was `emptyState`). */
@Component({
  selector: 'app-cart-empty', imports: [RouterLink, BtnIconsComponent], encapsulation: ViewEncapsulation.None, host: D,
  template: `<div class="cc-empty"><div class="cc-empty-icon"><i class="fa-regular fa-cart-shopping"></i></div><h4>{{ title() }}</h4><p class="lead">{{ text() }}</p><a routerLink="/shop-grid.html" class="cus-btn primary"><app-btn-icons />Browse Menu</a></div>`
})
export class CartEmptyComponent {
  readonly title = input.required<string>();
  readonly text = input.required<string>();
}

/** Coupon entry / applied box (was `couponBox`). */
@Component({
  selector: 'app-coupon-box', encapsulation: ViewEncapsulation.None, host: D,
  template: `<div class="cc-coupon">
@if (t().code && !t().couponError) {
  <div class="cc-coupon-applied"><span><i class="fa-solid fa-tag"></i> <b>{{ t().code }}</b> – {{ t().coupon!.label }}</span><button type="button" (click)="cart.removeCoupon()">Remove</button></div>
} @else {
  <div class="cc-coupon-form"><input type="text" class="cc-coupon-input" placeholder="Coupon code" maxlength="20" autocomplete="off" [value]="t().code || ''" (keydown.enter)="apply(inp.value); $event.preventDefault()" #inp><button type="button" (click)="apply(inp.value)">Apply</button></div>
  @if (t().couponError) { <div class="cc-coupon-msg err">{{ t().couponError }}</div> }
  @else { <div [class]="err() ? 'cc-coupon-msg err' : 'cc-coupon-msg'">{{ err() }}</div> }
}
@if (chips()) {
  <div class="cc-chips">@for (k of codes; track k) { <button type="button" class="cc-chip" [title]="coupons[k].label" (click)="apply(k)">{{ k }}</button> }</div>
}
</div>`
})
export class CouponBoxComponent {
  readonly cart = inject(CartService);
  private readonly ui = inject(UiState);
  readonly t = input.required<any>();
  readonly chips = input(false);
  readonly coupons = COUPONS;
  readonly codes = Object.keys(COUPONS);
  readonly err = signal('');
  apply(code: string) {
    const r = this.cart.applyCoupon(code);
    if (!r.ok) this.err.set(r.msg); else { this.err.set(''); this.ui.toast(r.msg); }
  }
}

/** Subtotal / delivery / coupon rows (was `summaryRows`). */
@Component({
  selector: 'app-summary-rows', encapsulation: ViewEncapsulation.None, host: D,
  template: `<div class="d-flex justify-content-between align-items-center mb-16"><p class="lead color-black">SUBTOTAL</p><p class="lead">{{ m(t().subtotal) }}</p></div>
<div class="d-flex justify-content-between align-items-center mb-16"><p class="lead color-black">DELIVERY</p><p class="lead">@if (t().delivery) { {{ m(t().delivery) }} } @else { <span class="cc-free">FREE</span> }</p></div>
@if (t().discount) { <div class="d-flex justify-content-between align-items-center mb-16"><p class="lead color-black">COUPON ({{ t().code }})</p><p class="lead cc-green">-{{ m(t().discount) }}</p></div> }
@if (t().delivery && t().subtotal < free) { <p class="cc-note">Add {{ m(free - t().subtotal) }} more for free delivery.</p> }`
})
export class SummaryRowsComponent {
  readonly t = input.required<any>();
  readonly free = FREE_DELIVERY_ABOVE;
  m = money;
}

/** Contents of the mini cart sidebar (`#cc-mini-body`). */
@Component({
  selector: '[appMiniCart]', imports: [RouterLink, BtnIconsComponent, CartQtyComponent, CartEmptyComponent, CouponBoxComponent, SummaryRowsComponent],
  encapsulation: ViewEncapsulation.None,
  template: `@if (!t().cart.length) {
  <div class="cc-mini-empty"><app-cart-empty title="Your cart is empty" text="Add something tasty to get started." /></div>
} @else {
  <ul class="product-list">
  @for (c of t().cart; track c.id) {
    <li class="product-item mb-24"><span class="item-image">@if (c.img) { <img [src]="c.img" [alt]="c.name"> }</span>
      <div class="product-text"><div class="d-flex justify-content-between align-items-start gap-2">
        <h6 class="mb-16 dark-gray">{{ c.name }}</h6>
        <button type="button" class="cc-x" (click)="cart.removeItem(c.id)" aria-label="Remove"><i class="fa-regular fa-xmark"></i></button></div>
        <div class="qp_row"><app-cart-qty [id]="c.id" [qty]="c.qty" /><h5 class="dark-gray">{{ m(c.price * c.qty) }}</h5></div></div></li>
  }
  </ul>
  <div class="cc-mini-foot"><app-coupon-box [t]="t()" />
    <div class="cc-mini-rows"><app-summary-rows [t]="t()" /></div>
    <div class="price-total mb-24"><h6>Total</h6><h5 class="color-primary">{{ m(t().total) }}</h5></div>
    <div class="action-buttons"><a routerLink="/cart.html" class="cus-btn outline"><app-btn-icons />View Cart</a><a routerLink="/checkout.html" class="cus-btn dark"><app-btn-icons />Checkout</a></div></div>
}`
})
export class MiniCartComponent {
  readonly cart = inject(CartService);
  readonly t = this.cart.totals;
  m = money;
}
