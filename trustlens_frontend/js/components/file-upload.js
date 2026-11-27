/**
 * TrustLens Reusable File Upload Component
 * Supports drag-and-drop, client-side validation, safe object URLs, and byte tracking
 */

import { Validation } from '../core/validation.js';

export class FileUploadComponent {
  constructor({
    containerSelector,
    category = 'image',
    onFileSelected = null,
    onFileRemoved = null
  }) {
    this.container = typeof containerSelector === 'string'
      ? document.querySelector(containerSelector)
      : containerSelector;
    this.category = category;
    this.onFileSelected = onFileSelected;
    this.onFileRemoved = onFileRemoved;

    this.currentFile = null;
    this.currentPreviewUrl = null;

    if (this.container) {
      this.render();
      this.bindEvents();
    }
  }

  setCategory(category) {
    this.category = category;
    this.clearFile();
    this.render();
    this.bindEvents();
  }

  render() {
    const hints = {
      image: 'JPEG, PNG, WebP, TIFF, HEIC up to 50MB',
      video: 'MP4, WebM, MOV, MKV up to 500MB',
      document: 'PDF, DOCX, Scanned PNG/JPEG up to 50MB'
    };

    const icons = {
      image: 'image',
      video: 'video',
      document: 'file-text'
    };

    this.container.innerHTML = `
      <div class="dropzone-container" id="dropzoneArea" tabindex="0" role="button" aria-label="Upload content file">
        <input type="file" id="fileInput" class="d-none" />
        <div class="dropzone-icon">
          <i data-lucide="${icons[this.category] || 'upload-cloud'}"></i>
        </div>
        <div class="dropzone-title">Click to upload or drag & drop</div>
        <div class="dropzone-hint">${hints[this.category] || 'Select content to verify'}</div>
        <div class="form-error mt-2" id="fileUploadError"></div>
      </div>

      <div class="file-preview-card d-none" id="filePreviewCard">
        <div id="fileThumbContainer"></div>
        <div class="flex-grow-1" style="min-width:0;">
          <div class="font-semibold text-sm text-truncate" id="previewFileName"></div>
          <div class="text-xs text-muted" id="previewFileSize"></div>
        </div>
        <button type="button" class="btn btn-outline btn-sm" id="btnRemoveFile" aria-label="Remove uploaded file">
          <i data-lucide="trash-2"></i> Remove
        </button>
      </div>
    `;

    if (window.lucide && typeof window.lucide.createIcons === 'function') {
      window.lucide.createIcons({ root: this.container });
    }
  }

  bindEvents() {
    const dropzone = this.container.querySelector('#dropzoneArea');
    const fileInput = this.container.querySelector('#fileInput');
    const removeBtn = this.container.querySelector('#btnRemoveFile');

    if (!dropzone || !fileInput) return;

    dropzone.addEventListener('click', () => fileInput.click());
    dropzone.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        fileInput.click();
      }
    });

    ['dragenter', 'dragover'].forEach(eventName => {
      dropzone.addEventListener(eventName, (e) => {
        e.preventDefault();
        dropzone.classList.add('dragover');
      });
    });

    ['dragleave', 'drop'].forEach(eventName => {
      dropzone.addEventListener(eventName, (e) => {
        e.preventDefault();
        dropzone.classList.remove('dragover');
      });
    });

    dropzone.addEventListener('drop', (e) => {
      const files = e.dataTransfer.files;
      if (files && files.length > 0) {
        this.handleFile(files[0]);
      }
    });

    fileInput.addEventListener('change', (e) => {
      if (e.target.files && e.target.files.length > 0) {
        this.handleFile(e.target.files[0]);
      }
    });

    if (removeBtn) {
      removeBtn.addEventListener('click', () => this.clearFile());
    }
  }

  handleFile(file) {
    const errorEl = this.container.querySelector('#fileUploadError');
    errorEl.style.display = 'none';
    errorEl.textContent = '';

    const validation = Validation.validateFile(file, this.category);
    if (!validation.valid) {
      errorEl.textContent = validation.error;
      errorEl.style.display = 'block';
      return;
    }

    this.currentFile = file;

    // Revoke previous object URL if any
    if (this.currentPreviewUrl) {
      URL.revokeObjectURL(this.currentPreviewUrl);
      this.currentPreviewUrl = null;
    }

    this.currentPreviewUrl = URL.createObjectURL(file);

    this.showPreview(file);

    if (typeof this.onFileSelected === 'function') {
      this.onFileSelected(file, this.currentPreviewUrl);
    }
  }

  showPreview(file) {
    const dropzone = this.container.querySelector('#dropzoneArea');
    const previewCard = this.container.querySelector('#filePreviewCard');
    const nameEl = this.container.querySelector('#previewFileName');
    const sizeEl = this.container.querySelector('#previewFileSize');
    const thumbContainer = this.container.querySelector('#fileThumbContainer');

    dropzone.classList.add('d-none');
    previewCard.classList.remove('d-none');

    nameEl.textContent = file.name;
    sizeEl.textContent = Validation.formatBytes(file.size);

    if (file.type.startsWith('image/')) {
      thumbContainer.innerHTML = `<img src="${this.currentPreviewUrl}" alt="Preview" class="file-thumb-preview" />`;
    } else if (file.type.startsWith('video/')) {
      thumbContainer.innerHTML = `
        <div class="file-thumb-preview d-flex items-center justify-center" style="background:#0B1729;color:#2DD4BF;">
          <i data-lucide="film" style="width:24px;height:24px;"></i>
        </div>
      `;
    } else {
      thumbContainer.innerHTML = `
        <div class="file-thumb-preview d-flex items-center justify-center" style="background:var(--color-surface-subtle);color:var(--color-primary-teal);">
          <i data-lucide="file-text" style="width:24px;height:24px;"></i>
        </div>
      `;
    }

    if (window.lucide && typeof window.lucide.createIcons === 'function') {
      window.lucide.createIcons({ root: thumbContainer });
    }
  }

  clearFile() {
    if (this.currentPreviewUrl) {
      URL.revokeObjectURL(this.currentPreviewUrl);
      this.currentPreviewUrl = null;
    }
    this.currentFile = null;

    const dropzone = this.container.querySelector('#dropzoneArea');
    const previewCard = this.container.querySelector('#filePreviewCard');
    const fileInput = this.container.querySelector('#fileInput');

    if (dropzone) dropzone.classList.remove('d-none');
    if (previewCard) previewCard.classList.add('d-none');
    if (fileInput) fileInput.value = '';

    if (typeof this.onFileRemoved === 'function') {
      this.onFileRemoved();
    }
  }

  getFile() {
    return this.currentFile;
  }
}
