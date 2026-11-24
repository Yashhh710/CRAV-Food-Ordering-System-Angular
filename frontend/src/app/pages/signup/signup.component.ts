import { Component, ElementRef, AfterViewInit, OnDestroy, ViewEncapsulation, inject } from '@angular/core';
import { Router } from '@angular/router';
import { RouterLink } from '@angular/router';
import { MiniCartComponent } from '../../shared/mini-cart.component';
import { TemplatePage } from '../../core/page';
import { AuthService } from '../../core/auth.service';
import { CartService } from '../../core/cart.service';
import { UiState } from '../../core/ui-state.service';

declare const $: any;

@Component({
  selector: 'app-page-signup',
  imports: [RouterLink, MiniCartComponent],
  templateUrl: './signup.component.html',
  encapsulation: ViewEncapsulation.None,
  host: { style: 'display: contents' }
})
export class SignupComponent extends TemplatePage {
  protected override readonly cartRuntime = true;
  readonly auth = inject(AuthService);
  readonly cart = inject(CartService);
  readonly ui = inject(UiState);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private timers: any[] = [];

  override ngAfterViewInit(): void {
    super.ngAfterViewInit();
    this.setup();
  }
  override ngOnDestroy(): void {
    super.ngOnDestroy();
    
    this.timers.forEach(t => { clearInterval(t); clearTimeout(t); });
  }
  private go(url: string) { this.router.navigateByUrl('/' + url.replace(/^\//, '')); }

  /** Port of the original inline page script. */
  private setup(): void {
    const root = this.host.nativeElement;
    const auth = this.auth, go = (u: string) => this.go(u);
    const $id = (id: string): any => root.querySelector('#' + id);
    const $q = (s: string): any => root.querySelector(s);
    const $qa = (s: string): any => root.querySelectorAll(s);
    const si = (fn: () => void, ms: number): any => { const t = setInterval(fn, ms); this.timers.push(t); return t; };
    const st = (fn: () => void, ms: number): any => { const t = setTimeout(fn, ms); this.timers.push(t); return t; };


                let signupForm = $id('crav-signup-form');
                let signupAlert = $id('signup-alert-msg');
                let signupBtn = $id('signup-submit-btn');
                let signupContainer = $id('signup-form-container');
                let otpContainer = $id('otp-verification-container');
                let otpAlert = $id('otp-alert-msg');
                let otpBtn = $id('otp-submit-btn');
                let resendBtn = $id('btn-resend-otp');
                let timerEl = $id('otp-timer');

                let currentEmail = '';
                let countdownInterval: any = null;
                let resendCooldown = 60;

                let params = new URLSearchParams(window.location.search);
                let verifyEmailParam = params.get('verifyEmail');
                let redirectUrl = params.get('redirect') || auth.getRedirect() || 'index.html';

                // Address toggle
                let toggleAddr = $id('toggle-signup-address');
                let addrFields = $id('signup-address-fields');
                toggleAddr.addEventListener('click', () => {
                    let isHidden = addrFields.style.display === 'none';
                    addrFields.style.display = isHidden ? 'block' : 'none';
                    toggleAddr.innerHTML = isHidden ? '<i class="fa-solid fa-minus-circle me-1"></i> - Hide Delivery Address' : '<i class="fa-solid fa-plus-circle me-1"></i> + Save Delivery Address (Optional)';
                });

                if (verifyEmailParam) {
                    showOtpScreen(verifyEmailParam);
                }

                // Signup Submit
                signupForm.addEventListener('submit', (e: any) => {
                    e.preventDefault();

                    let termsAgree = $id('terms-agree');
                    let termsError = $id('terms-error-msg');
                    if (termsAgree && !termsAgree.checked) {
                        termsError.style.display = 'block';
                        termsAgree.focus();
                        return;
                    } else if (termsError) {
                        termsError.style.display = 'none';
                    }

                    let firstName = $id('reg-fname').value.trim();
                    let lastName = $id('reg-lname').value.trim();
                    let email = $id('reg-email').value.trim();
                    let password = $id('reg-password').value;

                    let address = $id('reg-address') ? $id('reg-address').value.trim() : '';
                    let address2 = $id('reg-address2') ? $id('reg-address2').value.trim() : '';
                    let state = $id('reg-state') ? $id('reg-state').value.trim() : '';
                    let zipcode = $id('reg-zip') ? $id('reg-zip').value.trim() : '';

                    signupAlert.style.display = 'block';
                    signupAlert.className = 'alert alert-info py-2 mb-20';
                    signupAlert.textContent = 'Creating account & generating verification code...';
                    signupBtn.disabled = true;

                    auth.register({
                        firstName: firstName,
                        lastName: lastName,
                        email: email,
                        phone: '',
                        password: password,
                        address: address,
                        address2: address2,
                        state: state,
                        zipcode: zipcode
                    })
                    .then((res: any) => {
                        signupBtn.disabled = false;
                        if (res.success) {
                            showOtpScreen(email);
                        } else {
                            signupAlert.className = 'alert alert-danger py-2 mb-20';
                            signupAlert.textContent = res.message || 'Registration error.';
                        }
                    })
                    .catch((err: any) => {
                        signupBtn.disabled = false;
                        signupAlert.className = 'alert alert-danger py-2 mb-20';
                        signupAlert.textContent = 'Server connection error. Please make sure the CRAV server is running.';
                    });
                });

                function showOtpScreen(email: any) {
                    currentEmail = email;
                    signupContainer.style.display = 'none';
                    otpContainer.style.display = 'block';
                    $id('otp-target-email').textContent = email;
                    startOtpTimer(300); // 5 minutes
                    startResendCooldown();
                }

                // OTP Submit
                $id('otp-submit-form').addEventListener('submit', (e: any) => {
                    e.preventDefault();
                    let otp = $id('input-otp-code').value.trim();
                    if (!otp || otp.length !== 6) {
                        otpAlert.style.display = 'block';
                        otpAlert.className = 'alert alert-danger py-2 mb-20';
                        otpAlert.textContent = 'Please enter a valid 6-digit OTP code.';
                        return;
                    }

                    otpAlert.style.display = 'block';
                    otpAlert.className = 'alert alert-info py-2 mb-20';
                    otpAlert.textContent = 'Verifying OTP code...';
                    otpBtn.disabled = true;

                    auth.verifyOtp(currentEmail, otp)
                        .then((res: any) => {
                            otpBtn.disabled = false;
                            if (res.success) {
                                otpAlert.className = 'alert alert-success py-2 mb-20';
                                otpAlert.textContent = 'Account verified successfully! Redirecting...';
                                auth.clearRedirect();
                                st(() => {
                                    go(redirectUrl);
                                }, 1000);
                            } else {
                                otpAlert.className = 'alert alert-danger py-2 mb-20';
                                otpAlert.textContent = res.message || 'Verification failed.';
                            }
                        })
                        .catch(() => {
                            otpBtn.disabled = false;
                            otpAlert.className = 'alert alert-danger py-2 mb-20';
                            otpAlert.textContent = 'Server error during verification.';
                        });
                });

                // Resend OTP
                resendBtn.addEventListener('click', () => {
                    resendBtn.disabled = true;
                    otpAlert.style.display = 'block';
                    otpAlert.className = 'alert alert-info py-2 mb-20';
                    otpAlert.textContent = 'Sending new OTP code...';

                    auth.resendOtp(currentEmail)
                        .then((res: any) => {
                            if (res.success) {
                                otpAlert.className = 'alert alert-success py-2 mb-20';
                                otpAlert.textContent = res.message;
                                startOtpTimer(300);
                                startResendCooldown();
                            } else {
                                otpAlert.className = 'alert alert-danger py-2 mb-20';
                                otpAlert.textContent = res.message;
                            }
                        });
                });

                function startOtpTimer(seconds: any) {
                    clearInterval(countdownInterval);
                    let remaining = seconds;
                    function tick() {
                        let m = Math.floor(remaining / 60);
                        let s = remaining % 60;
                        timerEl.textContent = (m < 10 ? '0' + m : m) + ':' + (s < 10 ? '0' + s : s);
                        if (remaining <= 0) {
                            clearInterval(countdownInterval);
                            timerEl.textContent = 'Expired';
                            otpAlert.style.display = 'block';
                            otpAlert.className = 'alert alert-warning py-2 mb-20';
                            otpAlert.textContent = 'Your OTP has expired. Please click Resend OTP.';
                        }
                        remaining--;
                    }
                    tick();
                    countdownInterval = si(tick, 1000);
                }

                function startResendCooldown() {
                    resendBtn.disabled = true;
                    let cd = 60;
                    resendBtn.textContent = 'Resend in ' + cd + 's';
                    let cdInt = si(() => {
                        cd--;
                        if (cd <= 0) {
                            clearInterval(cdInt);
                            resendBtn.disabled = false;
                            resendBtn.textContent = 'Resend OTP';
                        } else {
                            resendBtn.textContent = 'Resend in ' + cd + 's';
                        }
                    }, 1000);
                }
  }
}
