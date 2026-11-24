import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';

declare const $: any;
declare const gsap: any;
declare const ScrollTrigger: any;
declare const ScrollSmoother: any;
declare const Power2: any;
declare const Expo: any;

/**
 * TypeScript port of the original `assets/js/app.js` (Royalfare template behaviours):
 * preloader, GSAP / ScrollSmoother hero animations, overlay menu, mini-cart toggle, header search popup,
 * nice-select, range sliders, slick sliders, quantity steppers, filter toggles, validation and odometer.
 *
 * The original ran once per page load. In the Angular app every route renders a fresh page, so
 * `init()` is called after the page view is created and `destroy()` restores everything on leave.
 */
@Injectable({ providedIn: 'root' })
export class TemplateInitService {
  private readonly router = inject(Router);
  private preloaderTimer: any = null;
  private submenuTimer: any = null;
  private smoother: any = null;

  init(): void {
    document.body.id = 'body';
    if (/Android|webOS|iPhone|iPad|iPod|BlackBerry|IEMobile|Nokia|Opera Mini/i.test(navigator.userAgent)) {
      $('body').addClass('is-mobile');
    }
    this.preloader();
    this.gsapInit();
    this.miniCart();
    this.searchFunction();
    this.searchToggle();
    this.niceSelect();
    this.billingAddress();
    this.countdownInit('.countdown', '2025/09/01');
    this.quantityHandle();
    this.ionRangeSlider();
    this.ionRangeSlider2();
    this.slick();
    this.filterToggle();
    this.formValidation();
    this.odometer();
  }

  destroy(): void {
    clearTimeout(this.preloaderTimer);
    clearTimeout(this.submenuTimer);
    try {
      if (typeof ScrollTrigger !== 'undefined') ScrollTrigger.getAll().forEach((t: any) => t.kill());
      const s = this.smoother || (typeof ScrollSmoother !== 'undefined' ? ScrollSmoother.get() : null);
      if (s) s.kill();
    } catch { /* nothing to kill */ }
    this.smoother = null;
    (window as any).MyScroll = undefined;
    $(window).off('.crav');
    $(document).off('.crav');
    $('html').removeClass('ui-no-scroll');
    $('body').removeClass(
      'ui-ol-menu-open show-sidebar-cart locked olm-toggle-no-click ui-header-tools-on ui-header-tools-dynamic-on is-mobile');
    document.body.removeAttribute('id');
  }

  // ---------------------------------------------------------------------------------------------

  private preloader(): void {
    this.preloaderTimer = setTimeout(() => { $('#preloader').hide('slow'); }, 3000);
  }

  private gsapInit(): void {
    gsap.registerPlugin(ScrollTrigger, ScrollSmoother);
    if (window.innerWidth > 1024) {
      this.smoother = ScrollSmoother.create({ smooth: 1, effects: true, smoothTouch: false, normalizeScroll: false });
      (window as any).MyScroll = this.smoother;
    }

    // Hero Banner 1
    if ($('.hero-banner-1').length) {
      if (window.innerWidth > 1199) {
        gsap.set('.img-1', { scale: 1, x: '0%' });
        gsap.set('.img-2', { scale: 0.4, x: '50%' });
        gsap.set('.img-3', { scale: 0.4, x: '100%' });
        gsap.set('.img-4', { scale: 0.4, x: '100%' });
        const innerAnimation = gsap.timeline({ defaults: { ease: 'power2.inOut' } })
          .to('.img-1', { scale: '0.2', x: '-135%', y: '13vw' })
          .to('.img-2', { scale: '1', x: '0%' }, '<')
          .to('.img-3', { x: '50%' }, '<')
          .to('.img-2', { scale: '0.17', x: '-119%', y: '13vw' })
          .to('.img-3', { scale: '1', x: '0%' }, '<')
          .to('.img-4', { x: '50%' }, '<')
          .to('.img-4', { scale: '1', x: '0%' })
          .to('.img-3', { scale: '0.2', x: '-101%', y: '12.6vw' }, '<');
        ScrollTrigger.create({ trigger: '#hero', scrub: true, pin: true, start: 'top top', end: '+=300%', animation: innerAnimation });
      }
    }

    // Hero Banner 2
    if ($('.hero-banner-2').length) {
      const background1 = 'radial-gradient(132.53% 136.13% at 42.11% -21.2%, rgba(251, 209, 213, 0.86) 0%, #E64A5B 17.5%, #D90019 32.5%, #D90019 50%, #8F1420 81.43%, #F02B3D 100%), #D90019';
      const background2 = 'radial-gradient(132.53% 136.13% at 42.11% -21.2%, rgba(251, 241, 209, 0.86) 0%, #EEC95B 17.5%, #D8B755 32.5%, #D7A50E 50%, #C69606 81.43%, #FDC10C 100%), #FFC82A';
      const background3 = 'radial-gradient(132.53% 136.13% at 42.11% -21.2%, rgba(251, 209, 209, 0.86) 0%, #EE5B5B 17.5%, #D85555 32.5%, #D70E0E 50%, #C60606 81.43%, #FD0C0C 100%), #830000';
      const background4 = 'radial-gradient(132.53% 136.13% at 42.11% -21.2%, rgba(209, 246, 251, 0.86) 0%, #5BDDEE 17.5%, #55C9D8 32.5%, #0EC0D7 50%, #06B0C6 81.43%, #0CE1FD 100%), #007483';
      const background5 = 'radial-gradient(132.53% 136.13% at 42.11% -21.2%, rgba(209, 251, 213, 0.86) 0%, #5BEE67 17.5%, #55D860 32.5%, #0ED71F 50%, #06C616 81.43%, #0CFD20 100%), #1CC52B';

      gsap.set('#hero', { background: background1 });
      const innerAnimation = gsap.timeline({ defaults: { ease: 'power2.inOut' } })
        .to('.dish', { rotate: '180deg' })
        .to('.title-1', { scale: '0.5', y: '-102%' }, '<')
        .to('.title-2', { scale: '1', y: '-102%' }, '<')
        .to('.fish-soup, .fish-soup path', { fillOpacity: 1 }, '<')
        .to('.mapo-tofu, .mapo-tofu path', { fillOpacity: 0.3 }, '<')
        .to('.elem-1', { opacity: '0' }, '<')
        .to('.elem-2', { opacity: '1' }, '<')
        .to('.dotted', { rotate: '30deg' }, '<')
        .to('#hero', { background: background2 }, '<')
        .to('.img-3', { opacity: '1' }, '<')

        .to('.dish', { rotate: '360deg' })
        .to('.title-2', { scale: '0.5', y: '-202%' }, '<')
        .to('.title-3', { scale: '1', y: '-202%' }, '<')
        .to('.chilli-chicken, .chilli-chicken path', { fillOpacity: 1 }, '<')
        .to('.fish-soup, .fish-soup path', { fillOpacity: 0.3 }, '<')
        .to('.elem-2', { opacity: '0' }, '<')
        .to('.elem-3', { opacity: '1' }, '<')
        .to('.dotted', { rotate: '65.61deg' }, '<')
        .to('#hero', { background: background3 }, '<')
        .to('.img-4', { opacity: '1' }, '<')

        .to('.dish', { rotate: '540deg' })
        .to('.title-3', { scale: '0.5', y: '-302%' }, '<')
        .to('.title-4', { scale: '1', y: '-302%' }, '<')
        .to('.lamb-chops, .lamb-chops path', { fillOpacity: 1 }, '<')
        .to('.chilli-chicken, .chilli-chicken path', { fillOpacity: 0.3 }, '<')
        .to('.elem-3', { opacity: '0' }, '<')
        .to('.elem-4', { opacity: '1' }, '<')
        .to('.dotted', { rotate: '104deg' }, '<')
        .to('#hero', { background: background4 }, '<')
        .to('.img-5', { opacity: '1' }, '<')

        .to('.dish', { rotate: '720deg' })
        .to('.title-4', { scale: '0.5', y: '-402%' }, '<')
        .to('.title-5', { scale: '1', y: '-402%' }, '<')
        .to('.vegetables, .vegetables path', { fillOpacity: 1 }, '<')
        .to('.lamb-chops, .lamb-chops path', { fillOpacity: 0.3 }, '<')
        .to('.elem-4', { opacity: '0' }, '<')
        .to('.elem-5', { opacity: '1' }, '<')
        .to('.dotted', { rotate: '135deg' }, '<')
        .to('#hero', { background: background5 }, '<');
      ScrollTrigger.create({ trigger: '#hero', scrub: true, pin: true, start: 'top top', end: '+=500%', animation: innerAnimation });
    }

    // Header tools
    if ($('.ui-header-tools').length) {
      $('body').addClass('ui-header-tools-on');
      if ($('.ui-header-tools-dynamic').length) {
        $('body').addClass('ui-header-tools-dynamic-on');
        const headerToolsPosition = () => {
          if (window.matchMedia('(max-width: 768px)').matches) {
            $('.ui-header-tools-dynamic').prependTo('#body-inner');
          } else {
            $('.ui-header-tools-dynamic').prependTo('.ui-header-tools');
          }
        };
        headerToolsPosition();
        $(window).on('resize.crav', headerToolsPosition);
      }
    }

    // Overlay menu
    const $olMenuToggleBtn = $('.ui-ol-menu-toggle-btn-text, .ui-ol-menu-toggle-btn');
    $olMenuToggleBtn.on('click', () => {
      $('html').toggleClass('ui-no-scroll');
      $('body').toggleClass('ui-ol-menu-open');
      if ($('body').hasClass('ui-ol-menu-open')) {
        $('body').addClass('olm-toggle-no-click');
        const tlIn = gsap.timeline({ onComplete: () => { $('body').removeClass('olm-toggle-no-click'); } });
        tlIn.to('.ui-overlay-menu', { duration: 0.4, autoAlpha: 1 });
        tlIn.from('.ui-ol-menu-list > li', { duration: 0.4, y: 80, autoAlpha: 0, stagger: 0.05, ease: Power2.easeOut, clearProps: 'all' });

        $('.ui-overlay-menu a, .ui-logo a')
          .not('[target="_blank"]').not('[href^="#"]').not('[href^="mailto"]').not('[href^="tel"]')
          .on('click', () => {
            gsap.set('#content-wrap, .ttgr-cat-nav', { autoAlpha: 0 });
            const tlClick = gsap.timeline();
            tlClick.to('.ui-ol-menu-list > li', { duration: 0.4, y: -80, autoAlpha: 0, stagger: 0.05, ease: Power2.easeIn });
          });

        if ($('.ui-sliding-sidebar-wrap').length) {
          gsap.to('.ui-sliding-sidebar-trigger', { duration: 1, autoAlpha: 0, ease: Expo.easeOut });
        }
      } else {
        $('body').addClass('olm-toggle-no-click');
        const tlOut = gsap.timeline({ onComplete: () => { $('body').removeClass('olm-toggle-no-click'); } });
        tlOut.to('.ui-ol-menu-list > li', { duration: 0.4, y: -80, autoAlpha: 0, stagger: 0.05, ease: Power2.easeIn });
        tlOut.to('.ui-overlay-menu', { duration: 0.4, autoAlpha: 0, clearProps: 'all' }, '+=0.2');
        tlOut.set('.ui-ol-menu-list > li', { clearProps: 'all' });

        if ($('.ui-sliding-sidebar-wrap').length) {
          gsap.to('.ui-sliding-sidebar-trigger', { duration: 1, autoAlpha: 1, ease: Expo.easeOut, clearProps: 'all' }, '-=0.3');
        }
        this.submenuTimer = setTimeout(() => {
          $('.ui-ol-submenu').slideUp(350);
          $('.ui-ol-submenu-trigger').removeClass('ui-ol-submenu-open');
        }, 500);
      }
      return false;
    });

    $('.ui-ol-menu-list')
      .on('mouseenter', function (this: any) { $(this).addClass('ui-ol-menu-hover'); })
      .on('mouseleave', function (this: any) { $(this).removeClass('ui-ol-menu-hover'); });

    const toggleSubmenu = ($this: any) => {
      if ($this.hasClass('ui-ol-submenu-open')) {
        $this.removeClass('ui-ol-submenu-open');
        $this.next().slideUp(350);
      } else {
        $this.parent().parent().find('.ui-ol-submenu').prev().removeClass('ui-ol-submenu-open');
        $this.parent().parent().find('.ui-ol-submenu').slideUp(350);
        $this.toggleClass('ui-ol-submenu-open');
        $this.next().slideToggle(350);
      }
    };
    $('.ui-ol-submenu-trigger > a').on('click', function (this: any) {
      if ($(this).is('[href^="#"]')) toggleSubmenu($(this).parent());
      return false;
    });
    $('.ui-ol-submenu-caret-wrap').on('click', function (this: any) {
      toggleSubmenu($(this).parent());
    });
  }

  private miniCart(): void {
    const $body = $('body');
    $('.cart-button, .close-button, #sidebar-cart-curtain').on('click', (e: any) => {
      e.preventDefault();
      $body.toggleClass('show-sidebar-cart');
      if ($('#sidebar-cart-curtain').is(':visible')) {
        $('#sidebar-cart-curtain').fadeOut(500);
      } else {
        $('#sidebar-cart-curtain').fadeIn(500);
      }
    });
  }

  private searchFunction(): void {
    // Header search popup submission handler across the entire site
    $('.search-popup__form').on('submit', (e: any) => {
      e.preventDefault();
      let val = $(e.currentTarget).find('input[name="search"], input[name="q"], #search').val() || '';
      val = $.trim(val);
      this.router.navigateByUrl(val ? ('/shop-grid.html?q=' + encodeURIComponent(val)) : '/shop-grid.html');
    });

    // If dynamic shop (#shop-products) is present, the shop page handles searchInput itself
    if ($('#shop-products').length) return;

    if ($('#searchInput').length) {
      $('#searchInput').on('input keyup', function (this: any) {
        const value = $.trim($(this).val().toLowerCase());
        $('.item-card').each(function (this: any) {
          const text = $(this).text().toLowerCase();
          $(this).toggle(!value || text.indexOf(value) > -1);
        });
      });
    }
  }

  private billingAddress(): void {
    if ($('#bill-address').length) {
      $('.billing-address-block').hide();
      $('#bill-address').on('change', function (this: any) {
        if ($(this).is(':checked')) $('.billing-address-block').hide('slow');
        else $('.billing-address-block').show('slow');
      });
    }
  }

  private countdownInit(selector: string, time: string): void {
    const eventCounter = $(selector);
    if (eventCounter.length) {
      eventCounter.countdown(time, function (this: any, e: any) {
        $(this).html(
          e.strftime(
            '<li><h3>%D</h3><p>Days</p></li>' +
            '<li><h3>%H</h3><p>Hrs</p></li>' +
            '<li><h3>%M</h3><p>Min</p></li>' +
            '<li><h3>%S</h3><p>Sec</p></li>'));
      });
    }
  }

  private searchToggle(): void {
    if ($('.search-toggler').length) {
      $('.search-toggler').on('click', (e: any) => {
        e.preventDefault();
        $('.search-popup').toggleClass('active');
        $('.mobile-nav__wrapper').removeClass('expanded');
        $('body').toggleClass('locked');
      });
    }
  }

  private niceSelect(): void {
    if ($('.has-nice-select').length) {
      $('.has-nice-select, .contact-form select').niceSelect();
    }
  }

  private ionRangeSlider(): void {
    const customValues = [0, 1, 2];
    $('.js-range-slider2').ionRangeSlider({ from: customValues.indexOf(1), to: customValues.indexOf(2), values: customValues });
  }

  private ionRangeSlider2(): void {
    const $range = $('.js-range-slider');
    const $inputFrom = $('.js-input-from');
    const $inputTo = $('.js-input-to');
    const min = 30, max = 300;
    let from = 0, to = 0;

    const updateInputs = (data: any) => {
      from = data.from;
      to = data.to;
      $inputFrom.prop('value', from);
      $inputTo.prop('value', to);
    };

    $range.ionRangeSlider({ skin: 'flat', type: 'double', min, max, from: 30, to: 300, onStart: updateInputs, onChange: updateInputs });
    const instance = $range.data('ionRangeSlider');

    $inputFrom.on('input', function (this: any) {
      let val = $(this).prop('value');
      if (val < min) val = min; else if (val > to) val = to;
      instance.update({ from: val });
    });
    $inputTo.on('input', function (this: any) {
      let val = $(this).prop('value');
      if (val < from) val = from; else if (val > max) val = max;
      instance.update({ to: val });
    });
  }

  private slick(): void {
    if ($('.testimonial-slider-slick').length) {
      $('.testimonial-slider-slick').slick({
        slidesToShow: 1, slidesToScroll: 1, arrows: true, centerPadding: '0', infinite: true, cssEase: 'linear',
        autoplay: false, autoplaySpeed: 2000, responsive: [{ breakpoint: 650, settings: { slidesToShow: 1 } }]
      });
    }
    if ($('.brands-slider-slick').length) {
      $('.brands-slider-slick').slick({
        slidesToShow: 5, arrows: false, dots: false, infinite: true, autoplay: true, cssEase: 'linear', autoplaySpeed: 0,
        speed: 6000, pauseOnFocus: false, pauseOnHover: false,
        responsive: [
          { breakpoint: 1399, settings: { slidesToShow: 4 } },
          { breakpoint: 767, settings: { slidesToShow: 3 } },
          { breakpoint: 575, settings: { slidesToShow: 2 } },
          { breakpoint: 450, settings: { slidesToShow: 1 } }
        ]
      });
    }
    $('.testimonial-slider').slick({
      speed: 800, lazyLoad: 'progressive', arrows: true, infinite: true, dots: false, autoplay: true,
      slidesToShow: 3, slidesToScroll: 1,
      responsive: [
        { breakpoint: 1199, settings: { slidesToShow: 2 } },
        { breakpoint: 767, settings: { slidesToShow: 1 } },
        { breakpoint: 492, settings: { slidesToShow: 1 } }
      ]
    });
    $('.prev-btn').on('click', function (this: any) { $('.' + $(this).attr('data-slide')).slick('slickPrev'); });
    $('.next-btn').on('click', function (this: any) { $('.' + $(this).attr('data-slide')).slick('slickNext'); });
  }

  private quantityHandle(): void {
    $('.decrement').on('click', function (this: any) {
      const qtyInput = $(this).closest('.quantity-wrap').children('.number');
      const qtyVal = parseInt(qtyInput.val());
      if (qtyVal > 0) qtyInput.val(qtyVal - 1);
    });
    $('.increment').on('click', function (this: any) {
      const qtyInput = $(this).closest('.quantity-wrap').children('.number');
      const qtyVal = parseInt(qtyInput.val());
      qtyInput.val(qtyVal + 1);
    });
  }

  private filterToggle(): void {
    if ($('.sidebar-widget').length) {
      $('.widget-title-row').on('click', function (this: any) {
        $(this).find('i').toggleClass('fa-horizontal-rule fa-plus', 'slow');
        $(this).find('i').toggleClass('fa-light fa-regular', 'slow');
        $(this).parents('.sidebar-widget').find('.widget-content-block').animate({ height: 'toggle' }, 'slow');
      });
    }
  }

  private formValidation(): void {
    if ($('.contact-form').length) $('.contact-form').validate();
    if ($('.login-form').length) $('.login-form').validate();
  }

  private odometer(): void {
    if ($('.count_one').length) {
      $('.count_one').appear(() => {
        $('.count_one').each(function (this: any) {
          $(this).html($(this).attr('data-count'));
        });
      });
    }
  }
}
