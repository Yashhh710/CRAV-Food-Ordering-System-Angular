import { AfterViewInit, Directive, OnDestroy, inject } from '@angular/core';
import { TemplateInitService } from './template-init.service';
import { UiState } from './ui-state.service';

/** Base for pages that were driven by the Royalfare `app.js` template script. */
@Directive()
export abstract class TemplatePage implements AfterViewInit, OnDestroy {
  protected readonly tpl = inject(TemplateInitService);
  private readonly uiState = inject(UiState);
  /** true when the original page also loaded crav_cart.js */
  protected readonly cartRuntime: boolean = false;

  ngAfterViewInit(): void {
    this.uiState.cartRuntime.set(this.cartRuntime);
    this.tpl.init();
  }
  ngOnDestroy(): void {
    this.tpl.destroy();
    this.uiState.cartRuntime.set(false);
  }
}
