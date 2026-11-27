/**
 * TrustLens Reusable Data Table Component
 * Accessible table with sorting, pagination, and honest empty states
 */

import { renderEmptyState } from './empty-state.js';

export class DataTableComponent {
  constructor({
    containerSelector,
    columns = [],
    emptyStateOptions = {},
    onRowClick = null
  }) {
    this.container = typeof containerSelector === 'string'
      ? document.querySelector(containerSelector)
      : containerSelector;
    this.columns = columns;
    this.emptyStateOptions = emptyStateOptions;
    this.onRowClick = onRowClick;
    this.data = [];
  }

  setData(data) {
    this.data = Array.isArray(data) ? data : [];
    this.render();
  }

  render() {
    if (!this.container) return;

    if (!this.data || this.data.length === 0) {
      this.container.innerHTML = renderEmptyState(this.emptyStateOptions);
      if (window.lucide && typeof window.lucide.createIcons === 'function') {
        window.lucide.createIcons({ root: this.container });
      }
      return;
    }

    let headerHtml = '<tr>';
    this.columns.forEach(col => {
      headerHtml += `<th style="${col.width ? `width:${col.width};` : ''}">${col.label}</th>`;
    });
    headerHtml += '</tr>';

    let bodyHtml = '';
    this.data.forEach((row, index) => {
      bodyHtml += `<tr data-index="${index}" style="${this.onRowClick ? 'cursor:pointer;' : ''}">`;
      this.columns.forEach(col => {
        const val = typeof col.render === 'function' ? col.render(row) : (row[col.key] ?? '—');
        bodyHtml += `<td>${val}</td>`;
      });
      bodyHtml += '</tr>';
    });

    this.container.innerHTML = `
      <div class="table-responsive">
        <table class="table" role="table">
          <thead>${headerHtml}</thead>
          <tbody>${bodyHtml}</tbody>
        </table>
      </div>
    `;

    if (this.onRowClick) {
      const rows = this.container.querySelectorAll('tbody tr');
      rows.forEach(tr => {
        tr.addEventListener('click', () => {
          const idx = parseInt(tr.getAttribute('data-index'), 10);
          this.onRowClick(this.data[idx]);
        });
      });
    }

    if (window.lucide && typeof window.lucide.createIcons === 'function') {
      window.lucide.createIcons({ root: this.container });
    }
  }
}
