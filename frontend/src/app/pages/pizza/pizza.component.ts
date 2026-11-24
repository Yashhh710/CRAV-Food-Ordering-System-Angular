import { Component, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TemplatePage } from '../../core/page';
import { CartService } from '../../core/cart.service';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { ProductCardDirective } from '../../shared/product-card.directive';

declare const $: any;

@Component({
  selector: 'app-page-pizza',
  imports: [RouterLink, MiniCartComponent, ProductCardDirective],
  templateUrl: './pizza.component.html',
  styles: [],
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class PizzaComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);

  /** Linked from/to date pickers (port of assets/js/date.js). */
  override ngAfterViewInit(): void {
    super.ngAfterViewInit();
    const fromPicker = $('.date_from').pickadate().pickadate('picker');
    const toPicker = $('.date_to').pickadate().pickadate('picker');
    if (!fromPicker || !toPicker) return;
    if (fromPicker.get('value')) toPicker.set('min', fromPicker.get('select'));
    if (toPicker.get('value')) fromPicker.set('max', toPicker.get('select'));
    fromPicker.on('set', (event: any) => {
      if (event.select) toPicker.set('min', fromPicker.get('select'));
      else if ('clear' in event) toPicker.set('min', false);
    });
    toPicker.on('set', (event: any) => {
      if (event.select) fromPicker.set('max', toPicker.get('select'));
      else if ('clear' in event) fromPicker.set('max', false);
    });
  }
}
