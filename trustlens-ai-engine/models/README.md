# TrustLens Models Directory

This directory is reserved for optional, authentic machine learning model weights (such as deepfake detection or AI-generated image classification models).

## Strict Authenticity Policy
In accordance with TrustLens forensic integrity requirements:
- The system **never** uses mock or fake model weights.
- If real weights (e.g., ONNX or PyTorch format) are not present in this directory, the AI Engine **will not fabricate results or claim model availability**.
- Instead, the engine transparently reports the capability as unavailable in both `GET /api/v1/capabilities` and in the `unavailable_capabilities` section of generated forensic reports.

## Supported Model Formats
- Deepfake / AI Face Detection: ONNX format (`deepfake_detector.onnx`) or PyTorch checkpoint (`deepfake_detector.pt`)
- AI-Generated Image Classifier: ONNX format (`ai_generated_classifier.onnx`)
