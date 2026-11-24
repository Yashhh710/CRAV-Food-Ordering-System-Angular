import { Component, ViewEncapsulation, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { TemplatePage } from '../../core/page';
import { CartService } from '../../core/cart.service';

@Component({
  selector: 'app-page-blog-detail',
  imports: [RouterLink, MiniCartComponent],
  templateUrl: './blog-detail.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class BlogDetailComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly cart = inject(CartService);
}
