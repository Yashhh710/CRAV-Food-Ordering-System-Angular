import { Injectable, computed, inject, signal } from '@angular/core';
import { UiState } from './ui-state.service';

export interface CartItem { id: string; name: string; price: number; img: string; qty: number; }
export interface Coupon { type: 'percent' | 'flat' | 'delivery'; value?: number; min: number; max?: number; label: string; }
export interface WishItem { id: string; name: string; price: number; img: string; desc: string; }

const KEY_CART = 'crav_cart';
const KEY_COUPON = 'crav_coupon';
const KEY_ORDERS = 'crav_orders';
const KEY_WISHLIST = 'crav_wishlist';
export const DELIVERY_FEE = 40;
export const FREE_DELIVERY_ABOVE = 500;

export const COUPONS: Record<string, Coupon> = {
  CRAV10: { type: 'percent', value: 10, min: 199, max: 100, label: '10% off (up to \u20B9100)' },
  WELCOME50: { type: 'flat', value: 50, min: 299, label: '\u20B950 off on orders above \u20B9299' },
  ROYAL20: { type: 'percent', value: 20, min: 599, max: 200, label: '20% off (up to \u20B9200)' },
  FREEDEL: { type: 'delivery', min: 0, label: 'Free delivery' }
};

export function money(n: any): string {
  n = Math.round((Number(n) || 0) * 100) / 100;
  return '\u20B9' + n.toLocaleString('en-IN', { minimumFractionDigits: n % 1 ? 2 : 0, maximumFractionDigits: 2 });
}
export function slug(s: any) { return String(s || '').toLowerCase().trim().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, ''); }
export function num(v: any) { const n = parseFloat(String(v == null ? '' : v).replace(/[^\d.]/g, '')); return isNaN(n) ? 0 : n; }

function load<T>(key: string, fallback: T): T {
  try { const v = JSON.parse(localStorage.getItem(key) as string); return v == null ? fallback : v; } catch { return fallback; }
}
function save(key: string, val: unknown) { try { localStorage.setItem(key, JSON.stringify(val)); } catch { /* storage full */ } }

/** Cart, coupon, wishlist and local order history state (port of the state half of crav_cart.js). */
@Injectable({ providedIn: 'root' })
export class CartService {
  private readonly ui = inject(UiState);

  readonly cart = signal<CartItem[]>(this.readArr(KEY_CART));
  readonly couponCode = signal<string>(load(KEY_COUPON, ''));
  readonly wishlist = signal<WishItem[]>(this.readArr(KEY_WISHLIST));

  readonly totals = computed(() => {
    const cart = this.cart();
    let subtotal = 0, count = 0;
    cart.forEach(c => { subtotal += c.price * c.qty; count += c.qty; });
    const code = this.couponCode();
    const cp = code ? COUPONS[code] : null;
    let discount = 0, freeDelivery = false, couponError = '';
    if (cp) {
      if (subtotal < cp.min) couponError = 'Add ' + money(cp.min - subtotal) + ' more to use ' + code + '.';
      else if (cp.type === 'percent') { discount = Math.round(subtotal * cp.value! / 100); if (cp.max) discount = Math.min(discount, cp.max); }
      else if (cp.type === 'flat') discount = Math.min(cp.value!, subtotal);
      else if (cp.type === 'delivery') freeDelivery = true;
    }
    let delivery = 0;
    if (count > 0) delivery = (subtotal >= FREE_DELIVERY_ABOVE || freeDelivery) ? 0 : DELIVERY_FEE;
    const total = Math.max(0, subtotal - discount + delivery);
    return { cart, count, subtotal, discount, delivery, total, code: cp ? code : '', coupon: cp, couponError, freeDelivery };
  });
  readonly badge = computed(() => { const c = this.totals().count; return c > 99 ? '99+' : String(c); });

  constructor() {
    // cross-tab sync, as in the original `storage` listener
    window.addEventListener('storage', e => {
      if (e.key === KEY_CART) this.cart.set(this.readArr(KEY_CART));
      if (e.key === KEY_COUPON) this.couponCode.set(load(KEY_COUPON, ''));
      if (e.key === KEY_WISHLIST) this.wishlist.set(this.readArr(KEY_WISHLIST));
    });
  }

  private readArr<T>(key: string): T[] { const v = load<any>(key, []); return Array.isArray(v) ? v : []; }
  private setCart(c: CartItem[]) { save(KEY_CART, c); this.cart.set(c); }

  addItem(item: { id: string; name: string; price: number; img?: string }, qty: number) {
    qty = Math.max(1, parseInt(String(qty), 10) || 1);
    const cart = this.cart().map(c => ({ ...c }));
    const found = cart.find(c => c.id === item.id);
    if (found) found.qty = Math.min(99, found.qty + qty);
    else cart.push({ id: item.id, name: item.name, price: item.price, img: item.img || '', qty: Math.min(99, qty) });
    this.setCart(cart);
  }
  setQty(id: string, qty: number) {
    this.setCart(this.cart().map(c => c.id === id ? { ...c, qty: Math.max(1, Math.min(99, qty)) } : c));
  }
  removeItem(id: string) { this.setCart(this.cart().filter(c => c.id !== id)); }
  clearCart() { localStorage.removeItem(KEY_COUPON); this.couponCode.set(''); this.setCart([]); }

  applyCoupon(raw: string): { ok: boolean; msg: string } {
    const code = String(raw || '').trim().toUpperCase();
    if (!code) return { ok: false, msg: 'Enter a coupon code.' };
    const cp = COUPONS[code];
    if (!cp) return { ok: false, msg: 'Invalid coupon code.' };
    const sub = this.totals().subtotal;
    if (sub < cp.min) return { ok: false, msg: 'Add ' + money(cp.min - sub) + ' more to use ' + code + '.' };
    save(KEY_COUPON, code);
    this.couponCode.set(code);
    return { ok: true, msg: code + ' applied!' };
  }
  removeCoupon() { localStorage.removeItem(KEY_COUPON); this.couponCode.set(''); }

  // ---- wishlist ----
  private setWishlist(w: WishItem[]) { save(KEY_WISHLIST, w); this.wishlist.set(w); }
  inWishlist(id?: string, name?: string) {
    return this.wishlist().some(x => (id && String(x.id) === String(id)) || (name && x.name === name));
  }
  toggleWishlist(item: { id?: string; name: string; price: number; img?: string; desc?: string }): boolean {
    if (!item || !item.name) return false;
    const list = [...this.wishlist()];
    const idx = list.findIndex(x => (item.id && String(x.id) === String(item.id)) || x.name === item.name);
    if (idx > -1) {
      list.splice(idx, 1); this.setWishlist(list);
      this.ui.toast(item.name + ' removed from Wishlist');
      return false;
    }
    list.push({ id: item.id || slug(item.name), name: item.name, price: Number(item.price) || 0, img: item.img || '',
      desc: item.desc || 'Freshly prepared and served hot with quality ingredients.' });
    this.setWishlist(list);
    this.ui.toast(item.name + ' added to Wishlist!');
    return true;
  }
  removeFromWishlist(id: string) {
    let removed: WishItem | undefined;
    const filtered = this.wishlist().filter(x => {
      if (String(x.id) === String(id) || x.name === id) { removed = x; return false; }
      return true;
    });
    this.setWishlist(filtered);
    this.ui.toast((removed ? removed.name : 'Item') + ' removed from Wishlist');
  }

  // ---- local order history (used by tracking) ----
  getOrders(): any[] { return this.readArr(KEY_ORDERS); }
  saveOrders(o: any[]) { save(KEY_ORDERS, o); }
  upsertOrderFirst(order: any) {
    const orders = this.getOrders().filter(o => o.id !== order.id);
    orders.unshift(order);
    this.saveOrders(orders);
  }

  // ---- delivery partners (assets/js/deliveryboy.json, deterministic by order id) ----
  async assignDeliveryBoy(orderId: string): Promise<any | null> {
    try {
      const r = await fetch('assets/js/deliveryboy.json');
      if (!r.ok) throw new Error(String(r.status));
      const d = await r.json();
      const list: any[] = Array.isArray(d) ? d : (d.deliveryBoys || d.delivery_boys || []);
      if (!list.length) return null;
      let hash = 0;
      const str = String(orderId || 'CRAV-DEFAULT');
      for (let i = 0; i < str.length; i++) { hash = ((hash << 5) - hash) + str.charCodeAt(i); hash |= 0; }
      return list[Math.abs(hash) % list.length];
    } catch (e) { console.error('CRAV: could not load deliveryboy.json', e); return null; }
  }
}
