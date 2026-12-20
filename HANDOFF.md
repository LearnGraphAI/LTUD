# LearnGraph AI — Figma handoff

## Điểm tiếp tục

Rà [Section 02 — Đăng nhập & Đăng ký](https://www.figma.com/design/npND9pJ69j6Gvo5QNbQS58/LearnGraph-AI-App-UI-UX?node-id=2210-1152). Người dùng yêu cầu kiểm tra đường vào từ Onboarding, nối những nút còn thiếu và làm rõ mũi tên, chú thích. Công việc dừng sau thông báo bắt đầu. Chưa ghi nhận chỉnh sửa Section 02 trong lượt đó.

## File Figma

- File LearnGraph AI App UI/UX, key `npND9pJ69j6Gvo5QNbQS58`. Trang Screens `0:1`.
- [Section 01 — Onboarding](https://www.figma.com/design/npND9pJ69j6Gvo5QNbQS58/LearnGraph-AI-App-UI-UX?node-id=7-2) có điểm bắt đầu prototype **Onboarding** tại frame `3:2`.
- [02.A1 — Đăng nhập](https://www.figma.com/design/npND9pJ69j6Gvo5QNbQS58/LearnGraph-AI-App-UI-UX?node-id=3-259) là đích hiện tại của các nút thoát Onboarding.

## Section 01 đã xác minh trên Figma

- **01.1 Bản đồ Tri thức** — frame `3:2`. Giới thiệu bản đồ, quét slide và Flashcard.
- **01.2 Flashcard và lịch ôn** — frame `21:88`. Thẻ được tạo từ Bản đồ Tri thức của môn học và có lịch nhắc ôn SM-2.
- Đã chuyển màn giới thiệu Trợ giảng Socratic AI `21:2` sang trang Tutor/Micro dưới dạng bản lưu trữ ẩn. Đã gỡ nội dung Phiên học vi mô khỏi Onboarding và vẽ lại mũi tên, số bước, chú thích.

| Màn nguồn | Nút đã xác minh | Màn đích trong prototype |
| --- | --- | --- |
| 01.1 | Tiếp tục (1/2) `24:3568` | 01.2 `21:88` |
| 01.1 | Bỏ qua `24:3561`, Đăng nhập `3:76` | 02.A1 Đăng nhập `3:259` |
| 01.2 | Quay lại `21:158` | 01.1 `3:2` |
| 01.2 | Bắt đầu ngay `24:3586`, Đăng nhập `21:162` | 02.A1 Đăng nhập `3:259` |

Đã đối chiếu ảnh canvas sau chỉnh sửa với sáu sự kiện `ON_CLICK` của Section 01 và xác minh đích `3:259` nằm trong Section 02. Việc chạy thử toàn bộ luồng ở chế độ Present còn chờ.

## Việc cần làm ở Section 02

1. Mở Section 02 và kiểm tra các frame đang hiển thị cùng tương tác prototype hiện có. Chạy thử bốn nút thoát Onboarding để xác nhận chúng mở 02.A1 Đăng nhập.
2. Lập danh sách các nút điều hướng trong Section 02, gồm Đăng nhập, Đăng ký, Quên mật khẩu, Quay lại và các bước nhập OTP hoặc đặt lại mật khẩu nếu đã có trên canvas. Xác định mỗi màn được mở từ nút nào và nút quay lại dẫn về đâu. Nối các nút còn thiếu theo frame hiện có. Nếu chưa có màn đích rõ ràng, ghi phần còn thiếu trong handoff.
3. Đối chiếu toàn bộ `ON_CLICK` với mũi tên trên canvas. Ghi tên nút, mã hoặc tên màn mở ra và đường quay lại. Kiểm tra riêng liên kết chuyển section và lối ra sau khi hoàn tất.
4. Rà canvas lần cuối để gỡ mũi tên cũ, nhãn sai và liên kết tới frame ẩn. Nếu thấy luồng khách cũ, đối chiếu trạng thái đã bỏ Guest trong dự án trước khi nối bất kỳ đường dẫn nào tới nó. Ghi rõ các đường đã kiểm tra và phần chưa chạy thử.

## Các quyết định thiết kế đã chốt

| Nơi | Phạm vi |
| --- | --- |
| 03 Trang chủ | Đã bỏ Hỏi AI Tutor và nút Bắt đầu học dẫn sang Phiên học vi mô. |
| 04 Môn học | Chi tiết có ba tab Tài liệu, Bản đồ và Lịch sử học. Đã gỡ đường vào Quiz node và Thư viện Quiz AI khỏi Bản đồ. |
| 05 Ôn tập | Tập trung vào Flashcard tự động từ Bản đồ Tri thức của môn học và lịch nhắc ôn SM-2. |
| 06 Hồ sơ & Cài đặt | Đã bỏ mục Trợ giảng Socratic AI, giữ nhắc ôn Flashcard. |
| Trang riêng | Quiz AI `2331:729`, AI Tutor & Phiên học vi mô `2329:763`, Quản trị hệ thống `2326:1061`. |

Trạng thái trên ghi nhận thiết kế và prototype Figma. Việc kiểm thử Android và API nằm ngoài phạm vi handoff này.
