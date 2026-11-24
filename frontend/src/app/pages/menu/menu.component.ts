import { Component, ElementRef, OnInit, ViewEncapsulation, afterNextRender, inject, signal, Injector } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { AuthService } from '../../core/auth.service';
import { CartService } from '../../core/cart.service';
import { MiniCartComponent } from '../../shared/mini-cart.component';

declare const ScrollTrigger: any;

const FALLBACK_DESC = 'Freshly prepared and served hot, made with quality ingredients.';
const IMG_DIR = 'assets/models/menu/';
const pick = (o: any, keys: string[]) => { for (const k of keys) if (o[k] != null && o[k] !== '') return o[k]; return ''; };

/** Accepts: [items], {categories:[{name,items}]}, {Category:[items]}, or [{category,items}] */
function normalize(data: any): { name: string; items: any[] }[] {
  const cats: { name: string; items: any[] }[] = [];
  const add = (name: string, items: any[]) => cats.push({ name, items: items || [] });
  if (Array.isArray(data)) {
    if (data.length && Array.isArray(data[0].items || data[0].products)) {
      data.forEach(c => add(pick(c, ['name', 'category', 'title']), c.items || c.products));
    } else {
      const map: Record<string, any[]> = {}, order: string[] = [];
      data.forEach(it => {
        const c = pick(it, ['category', 'type', 'section']) || 'Menu';
        if (!map[c]) { map[c] = []; order.push(c); }
        map[c].push(it);
      });
      order.forEach(c => add(c, map[c]));
    }
  } else if (data && typeof data === 'object') {
    const list = data.categories || data.menu || data.items || data.products;
    if (Array.isArray(list)) return normalize(list);
    Object.keys(data).forEach(k => {
      const v = data[k];
      if (Array.isArray(v)) add(k, v);
      else if (v && Array.isArray(v.items)) add(k, v.items);
    });
  }
  return cats;
}

@Component({
  selector: 'app-page-menu',
  imports: [RouterLink, MiniCartComponent],
  templateUrl: './menu.component.html',
  styles: ["\n            .menu-item-card .img-block img {\n                width: 100%;\n                aspect-ratio: 1 / 1;\n                object-fit: contain;\n                display: block;\n            }\n        "],
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class MenuComponent extends TemplatePage implements OnInit {
  protected override readonly cartRuntime = true;
  readonly auth = inject(AuthService);
  readonly cart = inject(CartService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly injector = inject(Injector);
  readonly cats = signal<{ name: string; items: any[] }[]>([]);
  readonly failed = signal(false);

  name(it: any) { return pick(it, ['name', 'title', 'item_name']); }
  desc(it: any) { return pick(it, ['short_description', 'description', 'desc', 'details']) || FALLBACK_DESC; }
  img(it: any) {
    const v = pick(it, ['image', 'img', 'photo', 'picture']);
    if (!v) return '';
    const s = String(v);
    if (/^(https?:)?\/\//.test(s) || s.indexOf('assets/') === 0) return s;
    return IMG_DIR + s.split('/').pop();
  }
  cost(it: any) {
    const v = pick(it, ['price', 'cost', 'amount']);
    if (v === '') return '';
    const s = String(v).trim();
    return /^[\d.,]+$/.test(s) ? '\u20B9' + s : s;
  }

  ngOnInit() {
    // Live menu from the database first, bundled JSON as fallback
    fetch('/api/public/menu')
      .then(r => { if (!r.ok) throw new Error(String(r.status)); return r.json(); })
      .then(res => {
        if (res && res.categories && res.categories.length) this.onData(res);
        else throw new Error('Empty database menu');
      })
      .catch(() => {
        fetch('assets/js/crav_menu.json')
          .then(r => { if (!r.ok) throw new Error(String(r.status)); return r.json(); })
          .then(data => this.onData(data))
          .catch(e => { this.failed.set(true); console.error('CRAV menu load failed:', e); });
      });
  }

  private onData(data: any) {
    this.cats.set(normalize(data));
    const refresh = () => {
      if (typeof ScrollTrigger !== 'undefined') ScrollTrigger.refresh();
      const ms = (window as any).MyScroll;
      if (ms && ms.refresh) ms.refresh();
    };
    setTimeout(refresh, 50);
    setTimeout(refresh, 300);
    afterNextRender(() => {
      this.host.nativeElement.querySelectorAll('#crav-menu img').forEach(img => {
        if (!(img as HTMLImageElement).complete) {
          img.addEventListener('load', refresh, { once: true });
          img.addEventListener('error', refresh, { once: true });
        }
      });
    }, { injector: this.injector });
  }
}
