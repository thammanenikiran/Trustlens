import requests
import json
import time
import os
import sys

BASE_URL = "http://localhost:3000/api/v1"

print("=" * 80)
print("TrustLens E2E Integration Test Suite")
print("Target Frontend Reverse Proxy:", BASE_URL)
print("=" * 80)

session = requests.Session()

# 1. Registration
print("\n[STEP 1] Testing User Registration...")
timestamp = int(time.time())
test_user = {
    "email": f"analyst_e2e_{timestamp}@trustlens.internal",
    "password": "SecurePassword123!",
    "firstName": "E2E",
    "lastName": "Analyst"
}

reg_res = session.post(f"{BASE_URL}/auth/register", json=test_user)
print(f"Registration HTTP Status: {reg_res.status_code}")
if reg_res.status_code not in (200, 201):
    print(f"Registration Response: {reg_res.text}")
    sys.exit(1)
reg_json = reg_res.json()
print("Registration Success:", reg_json.get("success", False))

# 2. Login
print("\n[STEP 2] Testing User Authentication & Session Establishment...")
login_payload = {
    "email": test_user["email"],
    "password": test_user["password"]
}

login_res = session.post(f"{BASE_URL}/auth/login", json=login_payload)
print(f"Login HTTP Status: {login_res.status_code}")
if login_res.status_code != 200:
    print(f"Login Response: {login_res.text}")
    sys.exit(1)
login_json = login_res.json()
user_data = login_json.get("data", {})
print(f"Logged in user: {user_data.get('email')} | Roles: {user_data.get('roles')}")

# Extract CSRF token if cookie is set
xsrf_token = session.cookies.get("XSRF-TOKEN")
if xsrf_token:
    session.headers.update({"X-XSRF-TOKEN": xsrf_token})
    print(f"Attached X-XSRF-TOKEN: {xsrf_token[:8]}...")

# 3. Session Verification (GET /auth/me)
print("\n[STEP 3] Verifying Session State (/auth/me)...")
me_res = session.get(f"{BASE_URL}/auth/me")
print(f"GET /auth/me Status: {me_res.status_code}")
assert me_res.status_code == 200, f"Session check failed: {me_res.text}"
me_json = me_res.json()
print("Authenticated user details:", me_json.get("data", {}).get("email"))

# 4. Multi-Format Asset Uploads (JPG, PNG, PDF, MP4)
print("\n[STEP 4] Uploading Real Media Files (JPG, PNG, PDF, MP4)...")
media_dir = os.environ.get(
    "TEST_MEDIA_DIR",
    os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "trustlens_backend", "src", "test", "resources", "media"))
)
test_files = [
    ("sample_image.jpg", "IMAGE", "image/jpeg"),
    ("sample_graphic.png", "IMAGE", "image/png"),
    ("sample_doc.pdf", "DOCUMENT", "application/pdf"),
    ("sample_video.mp4", "VIDEO", "video/mp4")
]

uploaded_assets = []
for filename, category, mime in test_files:
    filepath = os.path.join(media_dir, filename)
    assert os.path.exists(filepath), f"File not found: {filepath}"
    
    with open(filepath, "rb") as f:
        files = {"file": (filename, f, mime)}
        data = {"visibility": "PRIVATE"}
        res = session.post(f"{BASE_URL}/assets", files=files, data=data)
        
    print(f"Upload '{filename}' ({category}) Status: {res.status_code}")
    assert res.status_code in (200, 201), f"Upload failed for {filename}: {res.text}"
    asset_data = res.json().get("data", {})
    print(f"  Asset ID: {asset_data.get('id')}")
    print(f"  SHA-256: {asset_data.get('sha256Hash')}")
    print(f"  Size: {asset_data.get('fileSizeBytes')} bytes")
    uploaded_assets.append((filename, category, asset_data))

# 5. Starting Investigations & AI/Research Engine Processing
print("\n[STEP 5] Starting Investigations for all 4 Asset Types...")
investigations = []
for filename, category, asset in uploaded_assets:
    inv_payload = {
        "assetId": asset["id"],
        "title": f"Investigation: {filename}",
        "contentCategory": category,
        "sourceUrl": "https://trustlens.internal/samples",
        "userClaimContext": f"Auditing real {category} sample for structural integrity",
        "enableAiForensics": True,
        "enableExternalResearch": True
    }
    res = session.post(f"{BASE_URL}/investigations", json=inv_payload)
    print(f"Create Investigation for '{filename}' Status: {res.status_code}")
    assert res.status_code in (200, 201), f"Failed to create investigation: {res.text}"
    inv_data = res.json().get("data", {})
    print(f"  Investigation ID: {inv_data.get('id')} | Initial Status: {inv_data.get('processingStatus')}")
    investigations.append((filename, category, inv_data["id"]))

# 6. Polling Investigation Status
print("\n[STEP 6] Polling Investigation Statuses until Engine Completion...")
completed_investigations = []
for filename, category, inv_id in investigations:
    print(f"Polling status for {filename} (ID: {inv_id})...")
    for attempt in range(25):
        st_res = session.get(f"{BASE_URL}/investigations/{inv_id}/status")
        assert st_res.status_code == 200, f"Status poll failed: {st_res.text}"
        st_data = st_res.json().get("data", {})
        status = st_data.get("processingStatus")
        pct = st_data.get("progressPercentage", 0)
        jobs = st_data.get("jobs", [])
        print(f"  [Attempt {attempt+1}] Status: {status} | Progress: {pct}% | Jobs Count: {len(jobs)}")
        
        if status in ("COMPLETED", "PARTIALLY_COMPLETED"):
            completed_investigations.append((filename, category, inv_id, status))
            break
        elif status in ("FAILED", "CANCELLED"):
            print(f"  Investigation failed with status: {status}")
            completed_investigations.append((filename, category, inv_id, status))
            break
        time.sleep(1.5)

# 7. Verification Results & Real AI/Research Engine Evidence Inspection
print("\n[STEP 7] Inspecting Real Multi-Engine Forensic Evidence & Analysis...")
for filename, category, inv_id, status in completed_investigations:
    print(f"\n--- Findings for {filename} ({category}) [Status: {status}] ---")
    
    # Detail
    det_res = session.get(f"{BASE_URL}/investigations/{inv_id}")
    det_data = det_res.json().get("data", {})
    print(f"Assessment: {det_data.get('authenticityAssessment')}")
    print(f"Confidence: {det_data.get('confidenceScore')}")
    print(f"Integrity Status: {det_data.get('integrityStatus')}")
    print(f"Summary: {det_data.get('summary')}")
    
    # Evidence
    ev_res = session.get(f"{BASE_URL}/investigations/{inv_id}/evidence")
    ev_items = ev_res.json().get("data", [])
    print(f"Evidence Items Collected: {len(ev_items)}")
    for item in ev_items:
        print(f"  - [{item.get('evidenceType')}] {item.get('findingDetails') or item.get('description')} (Engine: {item.get('sourceEngine')})")
        
    # Analysis Results
    res_res = session.get(f"{BASE_URL}/investigations/{inv_id}/results")
    res_items = res_res.json().get("data", [])
    print(f"Analysis Results: {len(res_items)}")
    for r in res_items:
        print(f"  - Job Type: {r.get('jobType')} | Status: {r.get('status')} | Anomaly Score: {r.get('anomalyScore')}")

# 8. Report Generation & Download (PDF and JSON)
print("\n[STEP 8] Testing Report Generation & Download...")
sample_inv_id = completed_investigations[0][2]
rep_res = session.get(f"{BASE_URL}/reports/{sample_inv_id}")
print(f"GET /reports/{sample_inv_id} Status: {rep_res.status_code}")
if rep_res.status_code == 200:
    rep_data = rep_res.json().get("data", {})
    print(f"  Report Number: {rep_data.get('reportNumber')}")
    print(f"  Summary: {rep_data.get('executiveSummary')}")

# Download PDF
pdf_res = session.get(f"{BASE_URL}/reports/{sample_inv_id}/download?format=pdf")
print(f"Download PDF Status: {pdf_res.status_code} | Bytes: {len(pdf_res.content)}")
assert pdf_res.status_code == 200, "PDF download failed"

# Download JSON
json_rep_res = session.get(f"{BASE_URL}/reports/{sample_inv_id}/download?format=json")
print(f"Download JSON Status: {json_rep_res.status_code} | Bytes: {len(json_rep_res.content)}")
assert json_rep_res.status_code == 200, "JSON download failed"

# 9. Investigation History & Dashboard Metrics
print("\n[STEP 9] Verifying Investigation History & Real Dashboard Stats...")
hist_res = session.get(f"{BASE_URL}/investigations")
print(f"GET /investigations Status: {hist_res.status_code}")
hist_items = hist_res.json().get("data", {}).get("content", [])
print(f"Total User Investigations in DB: {len(hist_items)}")
assert len(hist_items) >= 4, "Expected at least 4 investigations in history"

stats_res = session.get(f"{BASE_URL}/investigations/dashboard-stats")
print(f"GET /investigations/dashboard-stats Status: {stats_res.status_code}")
stats_data = stats_res.json().get("data", {})
print("Dashboard Stats:", json.dumps(stats_data, indent=2))

# 10. Logout & Session Invalidation
print("\n[STEP 10] Testing User Logout & Session Invalidation...")
logout_res = session.post(f"{BASE_URL}/auth/logout")
print(f"Logout Status: {logout_res.status_code}")

me_after_logout = session.get(f"{BASE_URL}/auth/me")
print(f"GET /auth/me after logout: {me_after_logout.status_code} (Expected 401)")
assert me_after_logout.status_code in (401, 403), "Session was not properly invalidated!"

print("\n" + "=" * 80)
print("ALL END-TO-END WORKFLOW INTEGRATION TESTS PASSED PERFECTLY!")
print("=" * 80)
