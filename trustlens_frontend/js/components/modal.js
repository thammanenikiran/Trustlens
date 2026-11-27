/**
 * TrustLens Accessible Modal Dialog Component
 */

export class Modal {
  constructor(elementOrSelector) {
    this.modalEl = typeof elementOrSelector === 'string'
      ? document.querySelector(elementOrSelector)
      : elementOrSelector;

    if (!this.modalEl) return;

    this.backdrop = this.modalEl;
    this.dialog = this.modalEl.querySelector('.modal-dialog');
    this.closeButtons = this.modalEl.querySelectorAll('[data-dismiss="modal"]');
    this.previousActiveElement = null;

    this.bindEvents();
  }

  bindEvents() {
    this.closeButtons.forEach(btn => {
      btn.addEventListener('click', () => this.hide());
    });

    this.backdrop.addEventListener('click', (e) => {
      if (e.target === this.backdrop) {
        this.hide();
      }
    });

    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && this.isActive()) {
        this.hide();
      }
    });
  }

  isActive() {
    return this.backdrop && this.backdrop.classList.contains('active');
  }

  show() {
    if (!this.backdrop) return;
    this.previousActiveElement = document.activeElement;
    this.backdrop.classList.add('active');
    document.body.style.overflow = 'hidden';

    // Focus first interactive element in modal
    const focusable = this.dialog.querySelector('button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])');
    if (focusable) focusable.focus();
  }

  hide() {
    if (!this.backdrop) return;
    this.backdrop.classList.remove('active');
    document.body.style.overflow = '';

    if (this.previousActiveElement) {
      this.previousActiveElement.focus();
    }
  }
}
