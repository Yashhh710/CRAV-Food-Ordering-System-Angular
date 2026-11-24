import { Component, OnDestroy, OnInit, ViewEncapsulation, inject, signal, computed } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { CartService, money } from '../../core/cart.service';
import { AuthService } from '../../core/auth.service';
import { ApiService } from '../../core/api.service';
import { UiState } from '../../core/ui-state.service';
import { BtnIconsComponent } from '../../shared/btn-icons.component';
import { MiniCartComponent } from '../../shared/mini-cart.component';

/** Order tracking timeline (6 stages matching the original) */
const STAGES = [
  { key: 'confirmed', title: 'Order Confirmed', text: 'We have received and confirmed your order.', at: 0, icon: 'fa-circle-check' },
  { key: 'preparing', title: 'Preparing Your Food', text: 'Your food is being freshly prepared in our kitchen.', at: 15, icon: 'fa-utensils' },
  { key: 'packed', title: 'Food Packed', text: 'Packed hot with tamper-proof seal.', at: 35, icon: 'fa-box' },
  { key: 'out', title: 'Out for Delivery', text: 'Your delivery partner is on the way to your doorstep.', at: 65, icon: 'fa-motorcycle' },
  { key: 'arriving', title: 'Arriving Soon', text: 'Delivery partner is within 2 minutes of your location.', at: 100, icon: 'fa-location-dot' },
  { key: 'delivered', title: 'Delivered', text: 'Delivered! Enjoy your delicious CRAV meal.', at: 140, icon: 'fa-house-chimney' }
];
const DEMO_ORDER = (id: string) => ({
  id, placedAt: Date.now() - 40000,
  items: [{ id: 1, name: 'Zinger Burger', price: 159, qty: 2 }, { id: 5, name: 'Peri Peri Fries', price: 99, qty: 1 }, { id: 12, name: 'Cold Coffee', price: 89, qty: 1 }],
  subtotal: 506, delivery: 0, coupon: 'CRAV50', discount: 50, total: 456,
  payment: { method: 'UPI / Online', status: 'Paid' },
  customer: { firstName: 'Aarav', lastName: 'Sharma', phone: '+91 98200 55432', address: 'Flat 402, Royal Residency, Linking Road', state: 'Mumbai', zip: '400050' },
  deliveryBoy: null as any
});

@Component({
  selector: 'app-page-order-tracking',
  imports: [RouterLink, MiniCartComponent, BtnIconsComponent],
  templateUrl: './order-tracking.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class OrderTrackingComponent extends TemplatePage implements OnInit, OnDestroy {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  private readonly ui = inject(UiState);
  private readonly route = inject(ActivatedRoute);

  readonly stages = STAGES;
  readonly order = signal<any>(null);
  readonly orders = signal<any[]>([]);
  readonly now = signal(Date.now());
  readonly phase = signal(0);
  m = money;

  private readonly sec = computed(() => {
    const o = this.order();
    const start = o ? (o.placedAt ?? Date.parse(o.createdAt)) : Date.now();
    return (this.now() - start) / 1000;
  });
  readonly idx = computed(() => { let i = 0; STAGES.forEach((s, k) => { if (this.sec() >= s.at) i = k; }); return i; });
  readonly pct = computed(() => {
    const sec = this.sec(), last = STAGES.length - 1;
    if (!(sec >= 0)) return 0;
    if (sec >= STAGES[last].at) return 100;
    const i = this.idx(), a = STAGES[i].at, b = STAGES[i + 1].at;
    return Math.min(100, ((i + (sec - a) / (b - a)) / last) * 100);
  });
  readonly eta = computed(() => {
    const left = STAGES[STAGES.length - 1].at - this.sec();
    if (!(left > 0)) return 'Delivered';
    const s = Math.max(0, Math.ceil(left)), mm = Math.floor(s / 60), r = s % 60;
    return (mm < 10 ? '0' : '') + mm + ':' + (r < 10 ? '0' : '') + r;
  });
  readonly searchMsg = computed(() => this.phase() === 0 ? 'Locating nearby partner...'
    : this.phase() === 1 ? 'Found riders in your area, confirming pickup...' : 'Partner accepting order...');

  private tickTimer: any; private pollTimer: any; private searchTimers: any[] = [];
  private paintedId = '';

  ngOnInit() {
    this.tickTimer = setInterval(() => this.now.set(Date.now()), 1000);
    this.route.queryParamMap.subscribe(() => this.load());
    this.pollTimer = setInterval(() => {
      const wanted = this.wanted();
      if (!wanted) return;
      this.api.get('/api/orders/' + encodeURIComponent(wanted))
        .then(res => { if (res && res.success && res.order) this.syncAndPaint(res.order); }).catch(() => {});
    }, 3500);
  }
  override ngOnDestroy() {
    super.ngOnDestroy();
    clearInterval(this.tickTimer); clearInterval(this.pollTimer);
    this.searchTimers.forEach(clearTimeout);
  }

  private wanted() { return new URLSearchParams(location.search).get('order'); }
  name(o: any) { const c = o.customer || {}; return [c.firstName, c.lastName].join(' ').trim(); }
  addr(o: any) { const c = o.customer || {}; return [c.address, c.address2, c.state, c.zip].filter(Boolean).join(', '); }

  private async load() {
    const wanted = this.wanted();
    this.orders.set(this.cart.getOrders());
    if (wanted) {
      try {
        const res = await this.api.get('/api/orders/' + encodeURIComponent(wanted));
        if (res && res.success && res.order) {
          const so = res.order;
          if (!so.deliveryBoy) so.deliveryBoy = await this.cart.assignDeliveryBoy(so.id);
          this.syncAndPaint(so);
          return;
        }
      } catch { /* fall through to local */ }
    }
    this.fallbackLocal(wanted);
  }

  private syncAndPaint(serverOrder: any) {
    let found = false;
    let list = this.orders().map(o => { if (o.id === serverOrder.id) { found = true; return serverOrder; } return o; });
    if (!found) list = [serverOrder, ...list];
    this.cart.saveOrders(list);
    this.orders.set(list);
    this.paint(serverOrder);
  }

  private async fallbackLocal(wanted: string | null) {
    let list = this.orders();
    let order: any = list.find(o => (wanted ? o.id === wanted : true)) || null;
    if (order) {
      this.api.post('/api/orders', order, this.auth.getToken()).catch(() => {});
    } else {
      order = DEMO_ORDER(wanted || 'ORD-742918');
      list = [order];
      this.cart.saveOrders(list); this.orders.set(list);
      this.api.post('/api/orders', order, this.auth.getToken()).catch(() => {});
    }
    if (!order.deliveryBoy) {
      const boy = await this.cart.assignDeliveryBoy(order.id);
      if (boy) { order.deliveryBoy = boy; this.cart.saveOrders(list.map(o => o.id === order.id ? order : o)); }
    }
    this.paint(order);
  }

  private paint(order: any) {
    this.order.set(order);
    if (this.paintedId === order.id) return;
    this.paintedId = order.id;
    this.searchTimers.forEach(clearTimeout);
    this.phase.set(0);
    this.searchTimers = [
      setTimeout(() => this.phase.set(1), 2200),
      setTimeout(() => this.phase.set(2), 4400),
      setTimeout(() => {
        this.phase.set(3);
        const boy = this.order()?.deliveryBoy;
        this.ui.toast('Delivery Partner Found! ' + (boy ? boy.name : '') + ' has accepted your order.');
      }, 6000)
    ];
  }
}
