# Demo và kiểm tra trên máy thật

Test tự động (`MainFlowTest`) đã đi hết luồng chính với từ điển giả. Tài liệu này dành cho buổi demo và các thứ
chỉ kiểm tra được trên máy thật: gọi API thật, âm thanh, xoay màn hình, chế độ tối.

## Chuẩn bị

1. Cài bản debug: `./gradlew installDebug` (hoặc Run trong Android Studio), máy có mạng.
2. Nạp dữ liệu mẫu để các màn có sẵn số liệu (40 từ, 3 bài trắc nghiệm): xem `docs/demo-data.md` (PR #47).
   Muốn demo cả màn Chào mừng thì xóa dữ liệu app trước (`adb shell pm clear com.uit.vocabbuilder`), mở app và
   **để yên ở màn Chào mừng** trong lúc nạp; đừng đóng app cho tới khi demo xong bước 1. Sổ đã có từ thì lần mở
   sau app vào thẳng Tra từ. Nếu lỡ đóng, làm lại từ bước xóa dữ liệu.
3. Bật âm lượng media để nghe phát âm.

## Kịch bản demo (khoảng 5 phút)

| # | Màn | Thao tác | Điểm cần nói |
|---|-----|----------|--------------|
| 1 | Chào mừng | Mở app lần đầu, bấm **Bắt đầu** | Chỉ hiện một lần; người đã có sổ từ thì bỏ qua |
| 2 | Tra từ | Gõ `pragmatic`, bấm tìm | Gọi Free Dictionary API qua Retrofit |
| 3 | Chi tiết từ | Bấm loa, bấm **Lưu từ**, bấm tim | TextToSpeech; lưu vào Room; lần tra sau đọc được khi mất mạng |
| 4 | Tra từ | Quay lại, xem **Tra gần đây** | Lịch sử tra, bấm để mở lại |
| 5 | Lỗi | Bật chế độ máy bay, tra `whimsical`, tắt máy bay, bấm **Thử lại** | Thông báo lỗi rõ ràng theo từng loại |
| 6 | Sổ từ | Tìm `re`, lọc **Chưa nhớ**, sửa nghĩa một từ, đánh dấu **Đã biết** (có Hoàn tác) | Truy vấn và cập nhật Room, Flow tự cập nhật UI |
| 7 | Thẻ lật | Lật thẻ, đánh dấu vài từ | Trạng thái đã biết lưu ngay vào sổ |
| 8 | Trắc nghiệm | Chọn chế độ "Chọn nghĩa", làm hết bài, cố ý sai 1 câu, xem kết quả | Đáp án sai lấy từ chính sổ từ; kết quả được lưu |
| 9 | Thống kê | Xem tỉ lệ đúng, từ hay sai, mở một bài cũ | Đọc lại lịch sử quiz từ Room |

Từ ở bước 2 phải **chưa có trong sổ** (dữ liệu mẫu có sẵn `resilient`, `vivid`..., bấm nút lưu sẽ thành bỏ lưu). Từ ở
bước 5 phải **chưa lưu và chưa tra lần nào** trên máy đó, nếu không app hiện bản đã lưu thay vì lỗi mạng. Nếu tập
dượt trước thì xóa dữ liệu app rồi nạp lại, hoặc đổi từ khác không có trong `DemoData.kt`.

## Checklist trên máy thật

Đánh dấu khi đã thử; ghi lại máy / phiên bản Android đã dùng.

- [ ] Tra từ thật: có phiên âm, nhiều từ loại, ví dụ
- [ ] Từ không tồn tại (`qwertyx`): báo "Không tìm thấy"
- [ ] Mất mạng: báo lỗi mạng; từ đã lưu vẫn mở được ở màn Chi tiết
- [ ] Phát âm nghe được ở Chi tiết, Sổ từ, Thẻ lật, Trắc nghiệm
- [ ] Trắc nghiệm: đủ 4 chế độ; bàn phím không che ô gõ và nút **Kiểm tra** / **Không biết** (thử cả Android 14 và 15); máy chưa có giọng tiếng Anh thì Nghe và gõ báo rõ; đang làm dở bấm quay lại thì app hỏi trước khi thoát
- [ ] Cài đặt: đổi giọng / tốc độ rồi Nghe thử; đổi sáng / tối; đổi giờ nhắc sang vài phút sau thì có thông báo; tắt thì không
- [ ] Android 13+: bật themed icons, icon app đổi màu theo hình nền
- [ ] Xoay màn hình giữa chừng (đang gõ, đang lật thẻ, đang làm trắc nghiệm): không mất trạng thái
- [ ] Chế độ tối: chữ đọc được, không có nền trắng lóa
- [ ] Android 15 trở lên: nội dung không bị thanh trạng thái / thanh điều hướng che
- [ ] Bấm nhanh 2 lần vào một từ / nút quay lại: không mở trùng màn, không văng app
- [ ] Đóng app rồi mở lại: sổ từ, lịch sử tra, kết quả trắc nghiệm còn nguyên
- [ ] TalkBack: đọc được tên các tab, nút loa, nút tim, công tắc Đã biết
