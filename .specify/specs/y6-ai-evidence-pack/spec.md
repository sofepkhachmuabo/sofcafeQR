# Specification: Y6 - Tổng Hợp Minh Chứng Sử Dụng AI & Đóng Gói Nộp Bài LMS

**Feature Branch**: `main`  
**Status**: Approved via Gate 0 (`grill-me`)  
**Scope**: Y6 - SOF3033 Kiểm thử nâng cao cùng AI (`capheQR-main`)

## 1. User Scenarios & Requirements
- Tổng hợp đầy đủ **5 giai đoạn bắt buộc sử dụng AI** theo `Assignment.pdf`:
  1. Thiết kế Test Case & Test Plan (`Gen AI + RAG`): Prompt + bản chỉnh sửa.
  2. Viết Page Object & Test Script (`Gen AI`): Prompt + code AI gợi ý ban đầu vs code cuối.
  3. Xử lý lỗi & Debug (`Stack trace`): Log lỗi thật từ quá trình chạy dự án + cách AI hỗ trợ phân tích/sửa lỗi.
  4. Viết GitHub Actions (`.github/workflows/ci.yml`): Toàn bộ file YAML + giải thích chi tiết từng thành phần + minh chứng run thật trên GitHub Actions.
  5. Tối ưu & Review: Danh sách đề xuất cải tiến kỹ thuật/bảo mật + quyết định áp dụng hay hoãn lại kèm lý do.
- Xuất tài liệu Word đơn giản, rõ ràng, không màu mè tại Desktop (`Y6_MinhChung_SuDung_AI_CapheQR.docx`), đồng thời lưu bản Markdown `docs/Y6_MinhChung_SuDung_AI_CapheQR.md` vào repository GitHub.
- Đóng gói sản phẩm nộp LMS sạch (không lộ `db.local.properties`, `*.sql`, `target/`) tại `C:\Users\thanh\Desktop\LeMinhNhan_SOF3033_Assignment.zip`.

## 2. Acceptance Criteria (AC)
- **AC1**: `docs/Y6_MinhChung_SuDung_AI_CapheQR.md` bao quát đủ 5 giai đoạn theo rubric Y6; mọi trích dẫn code, file YAML, log lỗi, commit và GitHub Actions Run URL đều đối soát đúng thực tế trong codebase và log chạy thật.
- **AC2**: `C:\Users\thanh\Desktop\Y6_MinhChung_SuDung_AI_CapheQR.docx` (và bản đồng bộ `OneDrive\Desktop`) trình bày đơn giản, sạch sẽ, không màu mè, mở hợp lệ qua Word/Python kiểm tra cấu trúc.
- **AC3**: Đẩy `docs/Y6_MinhChung_SuDung_AI_CapheQR.md` và `.specify/specs/y6-ai-evidence-pack/` lên `origin/main` (`https://github.com/sofepkhachmuabo/sofcafeQR.git`), kiểm tra GitHub Actions CI chạy xanh sau commit mới nhất.
- **AC4**: `C:\Users\thanh\Desktop\LeMinhNhan_SOF3033_Assignment.zip` đóng gói source code sạch từ `git archive` (0 bí mật DB / `.sql` / PII), kèm đầy đủ các file Word Y2 và Y6; kiểm tra mở zip và rà soát danh sách file bên trong thành công.
