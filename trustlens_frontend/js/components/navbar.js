/**
 * TrustLens Topbar & Theme Controller
 * Manages Light/Dark themes and navigation events, and displays authenticated user details
 */

import { sessionManager } from '../core/session.js';

export class NavbarController {
  constructor() {
    this.themeToggleBtns = document.querySelectorAll('.theme-toggle-btn');
    this.mobileMenuBtn = document.querySelector('#publicMobileMenuBtn');
    this.publicNavMenu = document.querySelector('.public-nav-inner .nav-menu');

    this.initTheme();
    this.bindEvents();
    this.initUserProfile();
  }

  initTheme() {
    const savedTheme = localStorage.getItem('trustlens_theme');
    const systemPrefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
    const theme = savedTheme || (systemPrefersDark ? 'dark' : 'light');

    document.documentElement.setAttribute('data-theme', theme);
    this.updateThemeIcons(theme);
  }

  toggleTheme() {
    const currentTheme = document.documentElement.getAttribute('data-theme') || 'light';
    const newTheme = currentTheme === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', newTheme);
    localStorage.setItem('trustlens_theme', newTheme);
    this.updateThemeIcons(newTheme);
  }

  updateThemeIcons(theme) {
    this.themeToggleBtns.forEach(btn => {
      const iconEl = btn.querySelector('i, svg');
      if (iconEl) {
        iconEl.setAttribute('data-lucide', theme === 'dark' ? 'sun' : 'moon');
      }
    });
    if (window.lucide && typeof window.lucide.createIcons === 'function') {
      window.lucide.createIcons();
    }
  }

  async initUserProfile() {
    const initialsEl = document.querySelector('#topbarUserInitials, .user-avatar');
    if (!initialsEl) return;

    // Check session asynchronously
    const isAuthed = await sessionManager.checkSession();
    if (isAuthed) {
      const user = sessionManager.getUser();
      if (user) {
        const first = (user.firstName || user.name || 'U').charAt(0).toUpperCase();
        const last = (user.lastName || '').charAt(0).toUpperCase();
        initialsEl.textContent = `${first}${last || first}`;
        initialsEl.title = `${user.firstName || ''} ${user.lastName || ''} (${user.email || ''})`;
      }
    }
  }

  bindEvents() {
    this.themeToggleBtns.forEach(btn => {
      btn.addEventListener('click', () => this.toggleTheme());
    });

    if (this.mobileMenuBtn && this.publicNavMenu) {
      this.mobileMenuBtn.addEventListener('click', () => {
        this.publicNavMenu.classList.toggle('open');
      });
    }
  }
}
