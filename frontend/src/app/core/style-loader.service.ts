import { Injectable, inject } from '@angular/core';
import { DOCUMENT } from '@angular/common';
import { CanActivateFn } from '@angular/router';
import { Meta } from '@angular/platform-browser';

/**
 * The original site is multi-page: every HTML file links its own set of stylesheets, and a few pages
 * (landing page, mobile payment, admin) carry global resets that must not leak into the others.
 * This service keeps exactly the stylesheet set a page declares in <head>, in the same order,
 * and only activates the route once those files have loaded (no flash of unstyled content).
 */
@Injectable({ providedIn: 'root' })
export class StyleLoader {
  private readonly doc = inject(DOCUMENT);
  private readonly meta = inject(Meta);
  private readonly links = new Map<string, HTMLLinkElement>();
  private wanted: string[] = [];

  async use(urls: string[], viewport?: string): Promise<boolean> {
    if (viewport) this.meta.updateTag({ name: 'viewport', content: viewport });
    this.wanted = urls;
    await Promise.all(urls.map(u => this.ensure(u)));
    // keep the cascade order identical to the original <head>
    const head = this.doc.head;
    urls.forEach(u => head.appendChild(this.links.get(u)!));
    return true;
  }

  /** Remove stylesheets the current page no longer declares (called after navigation completes). */
  prune(): void {
    for (const [url, el] of [...this.links]) {
      if (!this.wanted.includes(url)) { el.remove(); this.links.delete(url); }
    }
  }

  private ensure(url: string): Promise<void> {
    const existing = this.links.get(url);
    if (existing) return Promise.resolve();
    return new Promise<void>(resolve => {
      const el = this.doc.createElement('link');
      el.rel = 'stylesheet';
      el.href = url;
      el.dataset['page'] = '1';
      el.onload = () => resolve();
      el.onerror = () => resolve();
      this.links.set(url, el);
      this.doc.head.appendChild(el);
    });
  }
}

export function pageGuard(styles: string[], viewport?: string): CanActivateFn {
  return () => inject(StyleLoader).use(styles, viewport);
}
