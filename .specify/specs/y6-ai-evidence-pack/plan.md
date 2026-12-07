# Architectural Plan: Y6 - AI Evidence Document & LMS Package

## 1. Evidence Extraction (Source & Log Grounded)
- Đọc lại `scratch/doc2.html` (Y2 RAG prompt/edited notes), `.github/workflows/ci.yml` (Y5 YAML), `pom.xml`, `LoginPage.java`, `EmployeePage.java`, `DrinkPage.java`, `ServletTestSupport.java`, và log lỗi thực tế từ `transcript.jsonl` / `steps/*/output.txt`.
- Ghi nhận đúng Run #1 GitHub Actions (`https://github.com/sofepkhachmuabo/sofcafeQR/actions/runs/47729141179`, artifact `capheqr-test-reports-1`).

## 2. Document Generation (Simple Clean Style)
- Tạo `docs/Y6_MinhChung_SuDung_AI_CapheQR.md` trong repo.
- Dùng template HTML tối giản (chữ đen nền trắng, viền bảng xám nhạt 1px, font Calibri/Segoe UI chuẩn báo cáo học thuật, không màu mè) kết xuất sang `Y6_MinhChung_SuDung_AI_CapheQR.docx` bằng `convert_to_docx.ps1` (Word COM) hoặc `python-docx` fallback nếu cần.

## 3. Git Sync & CI Verification
- Kiểm tra secret/PII, commit `docs/Y6_MinhChung_SuDung_AI_CapheQR.md` và `.specify/specs/y6-ai-evidence-pack/` lên `origin/main` (`sofcafeQR.git`), chờ xác nhận GitHub Actions xanh.

## 4. Clean LMS Zip Packaging
- Export source sạch từ `git archive --format=zip HEAD` (đảm bảo 100% không chứa `db.local.properties`, `*.sql`, `target/`, `.git/`).
- Kết hợp source sạch + `Y2_TestPlan_TestCase_CapheQR_DaChayY3.docx` + `Y2_Prompt_AI_Va_BanChinhSua.docx` + `Y6_MinhChung_SuDung_AI_CapheQR.docx` thành `C:\Users\thanh\Desktop\LeMinhNhan_SOF3033_Assignment.zip` (và copy sang `OneDrive\Desktop`).
- Kiểm tra integrity archive (`Compress-Archive` / `ZipFile::OpenRead`) xác nhận không lọt secret.
