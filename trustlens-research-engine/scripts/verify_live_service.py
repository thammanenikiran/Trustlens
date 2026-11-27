import json
import time
import httpx

BASE_URL = "http://127.0.0.1:8002"

def main():
    print("Testing TrustLens Research Engine on http://127.0.0.1:8002 ...\n")
    
    with httpx.Client(base_url=BASE_URL, timeout=10.0) as client:
        # 1. Test /health
        print("[1] GET /health")
        res = client.get("/health")
        print(f"Status: {res.status_code}")
        print(f"Response: {json.dumps(res.json(), indent=2)}\n")
        assert res.status_code == 200

        # 2. Test /api/v1/capabilities
        print("[2] GET /api/v1/capabilities")
        res = client.get("/api/v1/capabilities")
        print(f"Status: {res.status_code}")
        print(f"Response: {json.dumps(res.json(), indent=2)}\n")
        assert res.status_code == 200

        # 3. Test /api/v1/research/compare-reference
        print("[3] POST /api/v1/research/compare-reference (Text)")
        payload = {
            "candidate_text": "Government of India Ministry of Education Gazette Notification 2024",
            "reference_text": "Government of India Ministry of Education Gazette Notification 2024",
            "asset_id": "ASSET-LIVE-001"
        }
        res = client.post("/api/v1/research/compare-reference", json=payload)
        print(f"Status: {res.status_code}")
        print(f"Response: {json.dumps(res.json(), indent=2)}\n")
        assert res.status_code == 200

        # 4. Test /api/v1/research/text (Provider availability report)
        print("[4] POST /api/v1/research/text")
        payload = {
            "text": "Indian Institute of Technology Joint Entrance Examination 2024 Official Notice",
            "title": "IIT JEE 2024 Notice",
            "asset_id": "ASSET-TEXT-002"
        }
        res = client.post("/api/v1/research/text", json=payload)
        print(f"Status: {res.status_code}")
        print(f"Response: {json.dumps(res.json(), indent=2)}\n")
        assert res.status_code == 200

    print("All live endpoint checks passed successfully!")

if __name__ == "__main__":
    main()
