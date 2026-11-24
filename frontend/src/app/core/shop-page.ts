import { Directive, ElementRef, OnDestroy, OnInit, Injector, afterNextRender, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { TemplatePage } from './page';
import { CartService } from './cart.service';
import { ApiService } from './api.service';

declare const $: any;

const JSON_URL = 'assets/js/crav_menu.json';
const IMG_DIR = 'assets/models/menu/';
const FALLBACK_DESC = 'Freshly prepared and served hot, made with quality ingredients.';

export interface ShopItem { id: any; name: string; desc: string; img: string; price: number; category: string; rating: number | null; stock: boolean | null; }

function pick(o: any, keys: string[]) { for (const k of keys) if (o[k] != null && o[k] !== '') return o[k]; return null; }
function imgPath(v: any) {
  if (!v) return '';
  v = String(v);
  if (/^(https?:)?\/\//.test(v) || v.indexOf('assets/') === 0) return v;
  return IMG_DIR + v.split('/').pop();
}
function num(v: any) { const n = parseFloat(String(v == null ? '' : v).replace(/[^\d.]/g, '')); return isNaN(n) ? 0 : n; }
function toStock(v: any): boolean | null {
  if (v == null) return null;
  if (typeof v === 'boolean') return v;
  if (typeof v === 'number') return v > 0;
  const s = String(v).toLowerCase();
  if (/^(out|no|false|0|unavailable|sold)/.test(s)) return false;
  if (/^(in|yes|true|available|\d)/.test(s)) return true;
  return null;
}
/** Accepts [items], [{category, items}], {categories:[...]}, {Category:[items]} */
export function normalizeMenu(data: any): ShopItem[] {
  const out: ShopItem[] = [];
  const add = (it: any, cat: any) => {
    if (!it || typeof it !== 'object') return;
    const r = pick(it, ['rating', 'stars', 'review']);
    out.push({
      id: pick(it, ['id', 'slug', 'sku']) || out.length + 1,
      name: String(pick(it, ['name', 'title', 'item_name']) || ''),
      desc: String(pick(it, ['short_description', 'description', 'desc', 'details']) || FALLBACK_DESC),
      img: imgPath(pick(it, ['image', 'img', 'photo', 'picture'])),
      price: num(pick(it, ['price', 'cost', 'amount'])),
      category: String(cat || pick(it, ['category', 'type', 'section']) || 'Menu'),
      rating: r == null ? null : num(r),
      stock: toStock(pick(it, ['in_stock', 'inStock', 'available', 'availability', 'stock']))
    });
  };
  const walk = (d: any, cat: any): void => {
    if (Array.isArray(d)) {
      d.forEach(x => {
        const sub = x && (x.items || x.products);
        if (Array.isArray(sub)) walk(sub, pick(x, ['name', 'category', 'title']));
        else add(x, cat);
      });
    } else if (d && typeof d === 'object') {
      const list = d.categories || d.menu || d.items || d.products;
      if (Array.isArray(list)) return walk(list, cat);
      Object.keys(d).forEach(k => {
        const v = d[k];
        if (Array.isArray(v)) walk(v, k);
        else if (v && Array.isArray(v.items)) walk(v.items, k);
      });
    }
  };
  walk(data, null);
  return out;
}

/** Shared behaviour of the four shop pages (grid, grid + left/right sidebar, list): products from crav_menu.json,
 *  search, sort, category / price / stock / rating filters. */
@Directive()
export abstract class ShopPage extends TemplatePage implements OnInit, OnDestroy {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
  private readonly route = inject(ActivatedRoute);
  private readonly injector = inject(Injector);
  protected readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly items = signal<ShopItem[]>([]);
  readonly loaded = signal(false);
  readonly failed = signal(false);
  readonly q = signal<string[]>([]);
  readonly cats = signal<Set<string>>(new Set());
  readonly catSel = signal('');
  readonly stock = signal<Set<string>>(new Set());
  readonly stars = signal<Set<number>>(new Set());
  readonly min = signal(0);
  readonly max = signal(Infinity);
  readonly sort = signal('default');
  readonly starRange = [1, 2, 3, 4, 5];
  readonly starRows = [5, 4, 3, 2, 1];

  readonly results = computed(() => {
    const q = this.q(), cats = this.cats(), catSel = this.catSel(), stock = this.stock(), stars = this.stars();
    const min = this.min(), max = this.max();
    const a = this.items().filter(it => {
      if (q.length) { const hay = (it.name + ' ' + it.desc + ' ' + it.category).toLowerCase(); for (const w of q) if (hay.indexOf(w) < 0) return false; }
      if (cats.size && !cats.has(it.category)) return false;
      if (catSel && it.category !== catSel) return false;
      if (it.price < min || it.price > max) return false;
      if (stock.size) { if (it.stock === null) return false; if (!stock.has(it.stock ? 'in' : 'out')) return false; }
      if (stars.size) { if (it.rating == null || !stars.has(Math.round(it.rating))) return false; }
      return true;
    });
    switch (this.sort()) {
      case 'az': a.sort((x, y) => x.name.localeCompare(y.name)); break;
      case 'za': a.sort((x, y) => y.name.localeCompare(x.name)); break;
      case 'plow': a.sort((x, y) => x.price - y.price); break;
      case 'phigh': a.sort((x, y) => y.price - x.price); break;
    }
    return a;
  });
  readonly countLabel = computed(() => !this.loaded() ? 'Search Results'
    : this.q().length ? 'Search Results (' + this.results().length + ')' : 'All Products (' + this.results().length + ')');
  readonly categories = computed(() => {
    const counts = new Map<string, number>();
    this.items().forEach(i => counts.set(i.category, (counts.get(i.category) || 0) + 1));
    return [...counts].map(([name, count]) => ({ name, count }));
  });
  readonly hasStock = computed(() => this.items().some(i => i.stock !== null));
  readonly hasRating = computed(() => this.items().some(i => i.rating != null));
  readonly inCount = computed(() => this.items().filter(i => i.stock === true).length);
  readonly outCount = computed(() => this.items().filter(i => i.stock === false).length);
  readonly starCounts = computed(() => {
    const c: Record<number, number> = {};
    this.starRows.forEach(n => c[n] = this.items().filter(i => i.rating != null && Math.round(i.rating) === n).length);
    return c;
  });

  money(n: number) { return '\u20B9' + (Math.round(n * 100) / 100); }
  pad2(n: number) { return n < 10 ? '0' + n : String(n); }
  round(n: number | null) { return Math.round(n as number); }

  ngOnInit() {
    fetch(JSON_URL)
      .then(r => { if (!r.ok) throw new Error(String(r.status)); return r.json(); })
      .then(data => {
        const items = normalizeMenu(data);
        this.items.set(items);
        const prices = items.map(i => i.price);
        if (prices.length) {
          let min = Math.floor(Math.min(...prices)), max = Math.ceil(Math.max(...prices));
          if (max <= min) max = min + 1;
          this.priceBounds = { min, max };
          this.min.set(min); this.max.set(max);
        }
        this.loaded.set(true);
        this.syncQuery();
        afterNextRender(() => this.initWidgets(), { injector: this.injector });
      })
      .catch(e => { this.failed.set(true); console.error('CRAV shop load failed:', e); });
    this.route.queryParamMap.subscribe(() => { if (this.loaded()) this.syncQuery(); });
  }
  override ngOnDestroy() { super.ngOnDestroy(); clearTimeout(this.timer); }

  private priceBounds = { min: 0, max: 0 };
  private timer: any;

  private el<T extends HTMLElement>(sel: string) { return this.host.nativeElement.querySelector(sel) as T | null; }

  /** `?q=` / `?search=` pre-fills the search box (also used by the header search popup). */
  private syncQuery() {
    const sp = new URLSearchParams(location.search);
    const q = sp.get('q') || sp.get('search');
    const input = this.el<HTMLInputElement>('#searchInput');
    if (q && input) { input.value = q; this.setQuery(q); }
  }

  private setQuery(v: string) { this.q.set(String(v || '').toLowerCase().split(/\s+/).filter(Boolean)); }
  onSearchInput(e: Event) {
    clearTimeout(this.timer);
    const v = (e.target as HTMLInputElement).value;
    this.timer = setTimeout(() => this.setQuery(v), 80);
  }
  searchNow(input: HTMLInputElement, e?: Event) { e?.preventDefault(); clearTimeout(this.timer); this.setQuery(input.value); }

  toggleCat(name: string, on: boolean) { this.cats.update(s => { const n = new Set(s); on ? n.add(name) : n.delete(name); return n; }); }
  toggleStock(v: string, on: boolean) { this.stock.update(s => { const n = new Set(s); on ? n.add(v) : n.delete(v); return n; }); }
  toggleStar(v: number, on: boolean) { this.stars.update(s => { const n = new Set(s); on ? n.add(v) : n.delete(v); return n; }); }

  step(e: Event, d: number) {
    e.stopPropagation();
    const input = (e.currentTarget as HTMLElement).parentElement!.querySelector('input.number') as HTMLInputElement;
    const v = parseInt(input.value, 10) || 1;
    input.value = String(d > 0 ? Math.min(99, v + 1) : Math.max(1, v - 1));
  }

  reset() {
    const input = this.el<HTMLInputElement>('#searchInput');
    if (input) input.value = '';
    this.q.set([]); this.cats.set(new Set()); this.catSel.set(''); this.stock.set(new Set()); this.stars.set(new Set());
    const cat = this.el<HTMLSelectElement>('#shop-category');
    if (cat) { cat.value = ''; try { $(cat).niceSelect('update'); } catch { /* no plugin */ } }
  }

  /** jQuery plugin widgets: custom selects and the price range slider (as in the original page script). */
  private initWidgets() {
    const sort = this.el<HTMLSelectElement>('#shop-sort');
    if (sort) $(sort).on('change', () => this.sort.set(sort.value));
    const cat = this.el<HTMLSelectElement>('#shop-category');
    if (cat) {
      try { $(cat).niceSelect('update'); } catch { /* plugin missing */ }
      $(cat).on('change', () => this.catSel.set(cat.value));
    }
    const sliderEl = this.el('.js-range-slider');
    const fromInput = this.el<HTMLInputElement>('.js-input-from');
    const toInput = this.el<HTMLInputElement>('.js-input-to');
    const { min, max } = this.priceBounds;
    if (fromInput) fromInput.value = String(min);
    if (toInput) toInput.value = String(max);
    if (!sliderEl || !$.fn.ionRangeSlider) return;
    const onSlide = (d: any) => {
      this.min.set(d.from); this.max.set(d.to);
      if (fromInput) fromInput.value = d.from;
      if (toInput) toInput.value = d.to;
    };
    const $s = $(sliderEl);
    const opts = { type: 'double', min, max, from: min, to: max, step: 1, prefix: '\u20B9', onChange: onSlide, onFinish: onSlide };
    const inst = $s.data('ionRangeSlider');
    if (inst) inst.update(opts); else $s.ionRangeSlider(opts);
    const fromInputs = () => {
      let f = Math.min(Math.max(num(fromInput!.value), min), max);
      let t = Math.min(Math.max(num(toInput!.value), min), max);
      if (f > t) { const x = f; f = t; t = x; }
      fromInput!.value = String(f); toInput!.value = String(t);
      const s = $s.data('ionRangeSlider');
      if (s) s.update({ from: f, to: t });
      this.min.set(f); this.max.set(t);
    };
    if (fromInput) fromInput.addEventListener('change', fromInputs);
    if (toInput) toInput.addEventListener('change', fromInputs);
  }
}
