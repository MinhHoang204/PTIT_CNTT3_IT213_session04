Dù đã sử dụng JSON Schema hoặc getFormat Instructions() của Spring AI để hướng dẫn mô hình ngôn ngữ lớn (LLM), việc thực
hiện Defensive Validation ở tầng ứng dụng vẫn là yêu cầu bắt buộc vì các lý do sau:

## 1. Khái niệm "Probabilistic vs. Deterministic" (Xác suất vs. Định hình):
LLM hoạt động dựa trên mô hình xác suất sinh từ (Probabilistic), không phải là một chương trình chạy logic cố định (Deterministic).
Mô hình không thể đảm bảo 100% tuân thủ định dạng ở mọi trường hợp.

## 2. Hiện tượng Ảo giác (Hallucination) và Thiếu sót dữ liệu:
Trong thực tế, tài xế có thể nhắn tin thiếu thông tin (ví dụ: "Xe hỏng rồi cứu em" - không có mã đơn orderCode hay biển số 
licensePlate). Mặc dù Prompt yêu cầu trả về đủ trường, LLM có thể tự bịa ra thông tin giả hoặc trả về giá trị null / chuỗi rỗng "".

## 3. Bảo vệ tính toàn vẹn Cơ sở dữ liệu (Database Integrity):
Các bảng trong DB sản xuất có các ràng buộc cứng (NOT NULL, FOREIGN KEY, CHECK constraint). Nếu dữ liệu rác hoặc null đi qua được 
layer ứng dụng, nó sẽ gây ra DataIntegrityViolationException ở tầng ORM/JPA, khiến giao dịch bị văng lỗi không kiểm soát ở cấp độ 
thấp thay vì được catch xử lý êm đẹp ở tầng Service.

## 4. An toàn bảo mật và Logic nghiệp vụ phức tạp:
JSON Schema chỉ kiểm tra được kiểu dữ liệu thô (ví dụ: string), nhưng không thể kiểm tra ngữ nghĩa nghiệp vụ phức tạp như: Biển số 
xe có đúng quy chuẩn đăng ký hành chính hay không, mã đơn hàng có tồn tại trong hệ thống hay không, hay các giá trị Enum động.