/**
 * TrustLens Investigation Service
 * Full lifecycle integration with Spring Boot /api/v1/investigations and Python engines
 */

import { apiClient } from '../core/api-client.js';
import { API_ENDPOINTS } from '../config/api-endpoints.js';

export const InvestigationService = {
  /**
   * Complete multi-stage creation workflow:
   * 1. Upload multipart asset binary to /api/v1/assets (generates SHA-256 and stores file)
   * 2. Upload optional reference comparison file
   * 3. Submit structured investigation creation request to /api/v1/investigations
   */
  async startCompleteInvestigation({ file, category, title, sourceUrl, userClaimContext, referenceFile, onProgress }) {
    // Stage 1: Upload asset
    const assetFormData = new FormData();
    assetFormData.append('file', file);
    assetFormData.append('visibility', 'PRIVATE');

    if (onProgress) onProgress('uploading', 10);

    const asset = await apiClient.uploadWithProgress(
      API_ENDPOINTS.ASSETS.CREATE,
      assetFormData,
      (percent) => {
        if (onProgress) onProgress('uploading', percent);
      }
    );

    let referenceAssetId = null;
    if (referenceFile) {
      if (onProgress) onProgress('uploading_reference', 50);
      const refFormData = new FormData();
      refFormData.append('file', referenceFile);
      refFormData.append('visibility', 'PRIVATE');
      const refAsset = await apiClient.uploadWithProgress(API_ENDPOINTS.ASSETS.CREATE, refFormData);
      referenceAssetId = refAsset.id;
    }

    if (onProgress) onProgress('initializing', 100);

    // Stage 2: Create investigation record
    const payload = {
      assetId: asset.id,
      title: (title || file.name || 'Untitled Content').trim(),
      contentCategory: (category || 'image').toUpperCase(),
      sourceUrl: sourceUrl ? sourceUrl.trim() : null,
      userClaimContext: userClaimContext ? userClaimContext.trim() : null,
      referenceAssetId: referenceAssetId
    };

    const investigation = await apiClient.post(API_ENDPOINTS.INVESTIGATIONS.CREATE, payload);
    return {
      asset,
      investigation
    };
  },

  async getInvestigationById(id) {
    return await apiClient.get(API_ENDPOINTS.INVESTIGATIONS.GET_BY_ID(id));
  },

  async getInvestigationStatus(id) {
    return await apiClient.get(API_ENDPOINTS.INVESTIGATIONS.GET_STATUS(id));
  },

  async getInvestigationResults(id) {
    return await apiClient.get(API_ENDPOINTS.INVESTIGATIONS.GET_RESULTS(id));
  },

  async getInvestigationEvidence(id) {
    return await apiClient.get(API_ENDPOINTS.INVESTIGATIONS.GET_EVIDENCE(id));
  },

  async cancelInvestigation(id) {
    return await apiClient.post(API_ENDPOINTS.INVESTIGATIONS.CANCEL(id), {});
  },

  async retryFailedJobs(id) {
    return await apiClient.post(API_ENDPOINTS.INVESTIGATIONS.RETRY(id), {});
  },

  async listInvestigations(params = {}) {
    return await apiClient.get(API_ENDPOINTS.INVESTIGATIONS.LIST, params);
  },

  /**
   * Status polling with cleanup and completion notification
   */
  pollInvestigationStatus(id, onUpdate, intervalMs = 1500) {
    let cancelled = false;
    let timerId = null;

    const poll = async () => {
      if (cancelled) return;
      try {
        const status = await apiClient.get(API_ENDPOINTS.INVESTIGATIONS.GET_STATUS(id));
        if (cancelled) return;
        onUpdate(status);

        if (
          status.processingStatus === 'COMPLETED' ||
          status.processingStatus === 'FAILED' ||
          status.processingStatus === 'CANCELLED'
        ) {
          return;
        }
      } catch (err) {
        if (cancelled) return;
        console.warn('Status poll warning:', err);
      }
      if (!cancelled) {
        timerId = setTimeout(poll, intervalMs);
      }
    };

    poll();

    return () => {
      cancelled = true;
      if (timerId) clearTimeout(timerId);
    };
  },

  /**
   * Real user metrics calculated directly from user's actual investigation records
   */
  async getDashboardStats() {
    const listRes = await this.listInvestigations({ size: 100 });
    const items = listRes?.items || listRes?.content || [];

    let verified = 0;
    let mismatches = 0;
    let suspicious = 0;
    let pending = 0;
    let unverified = 0;

    const mediaCounts = { image: 0, video: 0, document: 0 };
    const dateCounts = {};

    items.forEach(item => {
      const assess = (item.authenticityAssessment || '').toUpperCase();
      const status = (item.processingStatus || '').toUpperCase();
      const cat = (item.contentCategory || '').toLowerCase();

      if (['VERIFIED_PROVENANCE', 'INTEGRITY_VERIFIED', 'AUTHENTIC'].includes(assess)) {
        verified++;
      } else if (['INTEGRITY_MISMATCH', 'MISMATCH'].includes(assess)) {
        mismatches++;
      } else if (['POTENTIALLY_MANIPULATED', 'POTENTIALLY_MISLEADING', 'SUSPICIOUS'].includes(assess)) {
        suspicious++;
      } else if (['QUEUED', 'RUNNING', 'CREATED', 'PENDING'].includes(status)) {
        pending++;
      } else {
        unverified++;
      }

      if (mediaCounts[cat] !== undefined) {
        mediaCounts[cat]++;
      }

      if (item.createdAt) {
        const dateStr = new Date(item.createdAt).toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
        dateCounts[dateStr] = (dateCounts[dateStr] || 0) + 1;
      }
    });

    const dates = Object.keys(dateCounts);
    const activityData = dates.length > 0 ? {
      labels: dates,
      datasets: [{
        label: 'Investigations',
        data: Object.values(dateCounts),
        borderColor: '#0D9488',
        backgroundColor: 'rgba(13, 148, 136, 0.1)',
        tension: 0.3
      }]
    } : null;

    const hasMedia = mediaCounts.image + mediaCounts.video + mediaCounts.document > 0;
    const distributionData = hasMedia ? {
      labels: ['Images', 'Videos', 'Documents'],
      datasets: [{
        data: [mediaCounts.image, mediaCounts.video, mediaCounts.document],
        backgroundColor: ['#0D9488', '#2DD4BF', '#142C49']
      }]
    } : null;

    return {
      total: items.length,
      verified,
      mismatches,
      suspicious,
      pending,
      unverified,
      activityData,
      distributionData
    };
  }
};
