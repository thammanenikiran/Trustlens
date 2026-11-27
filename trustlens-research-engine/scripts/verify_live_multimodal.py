import io
import json
from PIL import Image
from pypdf import PdfWriter
import httpx

BASE_URL = "http://127.0.0.1:8002"

def main():
    print("Verifying Live Multimodal Uploads against http://127.0.0.1:8002 ...\n")
    
    with httpx.Client(base_url=BASE_URL, timeout=15.0) as client:
        # 1. Test POST /api/v1/research/image
        print("[1] POST /api/v1/research/image")
        img = Image.new("RGB", (100, 100), color=(120, 50, 200))
        img_buf = io.BytesIO()
        img.save(img_buf, format="JPEG")
        img_bytes = img_buf.getvalue()
        
        files = {
            "file": ("sample_candidate.jpg", img_bytes, "image/jpeg"),
            "reference_file": ("sample_reference.jpg", img_bytes, "image/jpeg")
        }
        data = {"asset_id": "IMG-LIVE-55", "title": "Live Test Image"}
        res = client.post("/api/v1/research/image", files=files, data=data)
        print(f"Status: {res.status_code}")
        img_data = res.json()
        print(f"Research ID: {img_data['research_id']}")
        print(f"Assessment: {img_data['overall_assessment']['status']}")
        print(f"Summary: {img_data['overall_assessment']['summary']}")
        print(f"Limitations: {img_data['research_limitations']}\n")
        assert res.status_code == 200
        assert img_data["overall_assessment"]["status"] == "corroborated"
        
        # 2. Test POST /api/v1/research/document
        print("[2] POST /api/v1/research/document")
        pdf_writer = PdfWriter()
        pdf_writer.add_blank_page(width=100, height=100)
        pdf_writer.add_metadata({"/Title": "Autonomous Verification Report"})
        pdf_buf = io.BytesIO()
        pdf_writer.write(pdf_buf)
        pdf_bytes = pdf_buf.getvalue()
        
        doc_files = {
            "file": ("report_candidate.pdf", pdf_bytes, "application/pdf"),
            "reference_file": ("report_reference.pdf", pdf_bytes, "application/pdf")
        }
        doc_data = {"asset_id": "DOC-LIVE-88", "title": "Autonomous Verification Report"}
        res = client.post("/api/v1/research/document", files=doc_files, data=doc_data)
        print(f"Status: {res.status_code}")
        doc_data_res = res.json()
        print(f"Research ID: {doc_data_res['research_id']}")
        print(f"Assessment: {doc_data_res['overall_assessment']['status']}")
        print(f"Summary: {doc_data_res['overall_assessment']['summary']}")
        print(f"Limitations: {doc_data_res['research_limitations']}\n")
        assert res.status_code == 200
        assert doc_data_res["overall_assessment"]["status"] == "corroborated"

    print("All live multimodal endpoints verified successfully!")

if __name__ == "__main__":
    main()
