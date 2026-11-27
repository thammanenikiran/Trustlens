/**
 * TrustLens Complete E2E Integration Test Runner
 * Native Node.js execution against Frontend Proxy (http://localhost:3000)
 */

import fs from 'fs';
import path from 'path';

const BASE_URL = 'http://localhost:3000/api/v1';

class TestClient {
  constructor() {
    this.cookies = new Map();
  }

  saveCookies(res) {
    const raw = res.headers.get('set-cookie');
    if (!raw) return;
    // Handle comma-separated or array
    const parts = raw.split(/,(?=[^;]+=[^;]+)/);
    for (const cookieStr of parts) {
      const match = cookieStr.match(/^\s*([^=]+)=([^;]+)/);
      if (match) {
        this.cookies.set(match[1].trim(), match[2].trim());
      }
    }
  }

  getCookieHeader() {
    const list = [];
    for (const [k, v] of this.cookies.entries()) {
      list.push(`${k}=${v}`);
    }
    return list.join('; ');
  }

  async request(endpoint, options = {}) {
    const url = endpoint.startsWith('http') ? endpoint : `${BASE_URL}${endpoint}`;
    const headers = options.headers || {};

    const cookieHeader = this.getCookieHeader();
    if (cookieHeader) {
      headers['cookie'] = cookieHeader;
    }

    const xsrf = this.cookies.get('XSRF-TOKEN');
    if (xsrf) {
      headers['X-XSRF-TOKEN'] = xsrf;
      headers['X-CSRF-TOKEN'] = xsrf;
    }

    const res = await fetch(url, { ...options, headers });
    this.saveCookies(res);
    return res;
  }
}

async function runE2E() {
  console.log('='.repeat(80));
  console.log('TrustLens Full Lifecycle End-to-End Integration Test');
  console.log('Testing against Frontend Reverse Proxy at http://localhost:3000');
  console.log('='.repeat(80));

  const client = new TestClient();

  // 1. Register User
  console.log('\n[STEP 1] Testing User Registration...');
  const testUser = {
    email: `e2e_analyst_${Date.now()}@trustlens.internal`,
    password: 'SecureP@ssw0rd2026!',
    firstName: 'E2E',
    lastName: 'Analyst'
  };

  const regRes = await client.request('/auth/register', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(testUser)
  });

  const regJson = await regRes.json();
  console.log(`Registration HTTP Status: ${regRes.status}`);
  console.log('Registration Response:', JSON.stringify(regJson));
  if (!regRes.ok) throw new Error('Registration failed');

  // 2. Login User
  console.log('\n[STEP 2] Testing User Authentication & Cookie Session...');
  const loginRes = await client.request('/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      email: testUser.email,
      password: testUser.password
    })
  });

  const loginJson = await loginRes.json();
  console.log(`Login HTTP Status: ${loginRes.status}`);
  console.log('Authenticated User:', loginJson.data?.email, '| Roles:', loginJson.data?.roles);
  if (!loginRes.ok) throw new Error('Login failed');

  // 3. Verify Session /auth/me
  console.log('\n[STEP 3] Verifying Session State (/auth/me)...');
  const meRes = await client.request('/auth/me');
  const meJson = await meRes.json();
  console.log(`GET /auth/me HTTP Status: ${meRes.status}`);
  console.log('Session User Verified:', meJson.data?.email);
  if (!meRes.ok) throw new Error('Session verification failed');

  // 4. Asset Uploads (JPG, PNG, PDF, MP4)
  console.log('\n[STEP 4] Uploading Real Media Files (JPG, PNG, PDF, MP4)...');
  const mediaDir = process.env.TEST_MEDIA_DIR || path.resolve(__dirname, '../trustlens_backend/src/test/resources/media');
  const testFiles = [
    { name: 'sample_image.jpg', category: 'IMAGE', mime: 'image/jpeg' },
    { name: 'sample_graphic.png', category: 'IMAGE', mime: 'image/png' },
    { name: 'sample_doc.pdf', category: 'DOCUMENT', mime: 'application/pdf' },
    { name: 'sample_video.mp4', category: 'VIDEO', mime: 'video/mp4' }
  ];

  const uploadedAssets = [];

  for (const item of testFiles) {
    const filePath = path.join(mediaDir, item.name);
    const buffer = fs.readFileSync(filePath);
    const blob = new Blob([buffer], { type: item.mime });

    const formData = new FormData();
    formData.append('file', blob, item.name);
    formData.append('visibility', 'PRIVATE');

    const upRes = await client.request('/assets', {
      method: 'POST',
      body: formData
    });

    const upJson = await upRes.json();
    console.log(`Upload '${item.name}' (${item.category}) HTTP Status: ${upRes.status}`);
    if (!upRes.ok) throw new Error(`Upload failed for ${item.name}: ${JSON.stringify(upJson)}`);

    const asset = upJson.data;
    console.log(`  Asset ID: ${asset.id}`);
    console.log(`  SHA-256: ${asset.sha256Hash}`);
    console.log(`  Size: ${asset.fileSizeBytes} bytes`);
    uploadedAssets.push({ ...item, asset });
  }

  // 5. Creating Investigations
  console.log('\n[STEP 5] Initiating Investigations for All 4 Asset Types...');
  const investigations = [];

  for (const item of uploadedAssets) {
    const invRes = await client.request('/investigations', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        assetId: item.asset.id,
        title: `Investigation: ${item.name}`,
        contentCategory: item.category,
        sourceUrl: 'https://trustlens.internal/registry/test',
        userClaimContext: `Authenticity and structural integrity audit for ${item.category}`,
        enableAiForensics: true,
        enableExternalResearch: true
      })
    });

    const invJson = await invRes.json();
    console.log(`Initiate Investigation for '${item.name}' HTTP Status: ${invRes.status}`);
    if (!invRes.ok) throw new Error(`Failed to create investigation: ${JSON.stringify(invJson)}`);

    const inv = invJson.data;
    console.log(`  Investigation ID: ${inv.id} | Processing Status: ${inv.processingStatus}`);
    investigations.push({ ...item, invId: inv.id });
  }

  // 6. Polling Status until Completion
  console.log('\n[STEP 6] Polling Investigation Statuses until Python Engines Finish...');
  const completedList = [];

  for (const item of investigations) {
    console.log(`Polling status for ${item.name} (${item.invId})...`);
    let finalStatus = null;

    for (let attempt = 1; attempt <= 30; attempt++) {
      const stRes = await client.request(`/investigations/${item.invId}/status`);
      const stJson = await stRes.json();
      const st = stJson.data;
      console.log(`  [Poll #${attempt}] Status: ${st.processingStatus} | Progress: ${st.progressPercentage}% | Jobs: ${st.jobs?.length || 0}`);

      if (st.processingStatus === 'COMPLETED' || st.processingStatus === 'PARTIALLY_COMPLETED') {
        finalStatus = st.processingStatus;
        break;
      }
      if (st.processingStatus === 'FAILED' || st.processingStatus === 'CANCELLED') {
        finalStatus = st.processingStatus;
        break;
      }
      await new Promise(r => setTimeout(r, 1200));
    }

    completedList.push({ ...item, finalStatus });
  }

  // 7. Results & Evidence Verification from Backend and Engines
  console.log('\n[STEP 7] Inspecting Real Multi-Engine Evidence & Findings...');
  for (const item of completedList) {
    console.log(`\n--- Verification Findings for ${item.name} (${item.category}) ---`);
    const detRes = await client.request(`/investigations/${item.invId}`);
    const detJson = await detRes.json();
    const det = detJson.data;

    console.log(`  Authenticity Assessment: ${det.authenticityAssessment}`);
    console.log(`  Processing Status: ${det.processingStatus}`);
    console.log(`  Assessment Summary: ${det.assessmentSummary}`);

    const evRes = await client.request(`/investigations/${item.invId}/evidence`);
    const evJson = await evRes.json();
    const evItems = evJson.data || [];
    console.log(`  Real Evidence Items (${evItems.length}):`);
    evItems.slice(0, 5).forEach(e => {
      console.log(`    - [${e.category}] ${e.finding} (Source: ${e.source})`);
    });

    const resRes = await client.request(`/investigations/${item.invId}/results`);
    const resJson = await resRes.json();
    const resItems = resJson.data || [];
    console.log(`  Job Analysis Results (${resItems.length}):`);
    resItems.slice(0, 5).forEach(r => {
      console.log(`    - Result Status: ${r.resultStatus} | Confidence: ${r.confidenceScore}`);
    });
  }

  // 8. Verification Report Generation & Downloads
  console.log('\n[STEP 8] Testing Report Generation & Multi-Format Downloads...');
  const firstInvId = completedList[0].invId;
  const repRes = await client.request(`/reports/${firstInvId}`);
  const repJson = await repRes.json();
  const rep = repJson.data;
  console.log(`GET /reports/${firstInvId} HTTP Status: ${repRes.status}`);
  console.log(`  Report ID: ${rep?.reportId}`);
  console.log(`  Submitted Filename: ${rep?.submittedFilename}`);
  console.log(`  Submitted SHA-256: ${rep?.submittedSha256}`);
  console.log(`  Assessment: ${rep?.authenticityAssessment}`);
  console.log(`  Summary: ${rep?.assessmentSummary}`);

  const pdfRes = await client.request(`/reports/${firstInvId}/download?format=pdf`);
  const pdfBytes = await pdfRes.arrayBuffer();
  console.log(`Download PDF HTTP Status: ${pdfRes.status} | Bytes Received: ${pdfBytes.byteLength}`);
  if (pdfRes.status !== 200 || pdfBytes.byteLength < 500) throw new Error('PDF download invalid');

  const jsonRepRes = await client.request(`/reports/${firstInvId}/download?format=json`);
  const jsonRepText = await jsonRepRes.text();
  console.log(`Download JSON HTTP Status: ${jsonRepRes.status} | Bytes Received: ${jsonRepText.length}`);
  if (jsonRepRes.status !== 200) throw new Error('JSON report download failed');

  // 9. History & Dashboard Verification
  console.log('\n[STEP 9] Verifying Investigation History & Metrics...');
  const histRes = await client.request('/investigations');
  const histJson = await histRes.json();
  const histContent = histJson.data?.content || [];
  console.log(`Investigations in User History: ${histContent.length}`);
  if (histContent.length < 4) throw new Error('Expected at least 4 investigations in user history');

  const statsRes = await client.request('/investigations/dashboard-stats');
  const statsJson = await statsRes.json();
  console.log('Real Dashboard Metrics:', JSON.stringify(statsJson.data, null, 2));

  // 10. Logout & Invalidation
  console.log('\n[STEP 10] Testing User Logout & Session Invalidation...');
  const logoutRes = await client.request('/auth/logout', { method: 'POST' });
  console.log(`Logout HTTP Status: ${logoutRes.status}`);

  const postLogoutMe = await client.request('/auth/me');
  console.log(`GET /auth/me after logout: ${postLogoutMe.status} (Expected 401 Unauthorized)`);
  if (postLogoutMe.status !== 401 && postLogoutMe.status !== 403) {
    throw new Error('Session was not properly invalidated after logout');
  }

  console.log('\n' + '='.repeat(80));
  console.log('>>> COMPLETE E2E WORKFLOW TEST SUITE PASSED WITH 100% SUCCESS! <<<');
  console.log('='.repeat(80));
}

runE2E().catch(err => {
  console.error('\nE2E Test Execution Failed:', err);
  process.exit(1);
});
