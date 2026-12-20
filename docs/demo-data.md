# Dữ liệu demo

Bộ dữ liệu cố định để demo và chụp màn hình, khớp với số liệu trên bản thiết kế Figma. Nằm trong `app/src/debug`
nên chỉ có ở bản debug, bản release không chứa.

| Màn | Dữ liệu |
|-----|---------|
| Tra từ | 8 từ đã tra; gần nhất là resilient, serendipity, vivid |
| Sổ từ vựng | 40 từ: 25 đã biết, 15 chưa nhớ, 6 yêu thích; trên cùng là resilient, serendipity, ubiquitous |
| Trắc nghiệm | 40 nghĩa khác nhau nên câu nào cũng đủ 3 đáp án sai |
| Thống kê | 3 bài, đúng 22/30 (73%), 18 từ đã luyện; bài mới nhất 8/10 cách đây 2 giờ, hôm qua 6/10, ba ngày trước 8/10 |
| Từ hay sai | ubiquitous sai 3/3, ephemeral sai 2/3, rồi ba từ sai 1/1 |

Mốc thời gian tính lùi từ lúc nạp, nên hãy nạp ngay trước buổi demo để có "2 giờ trước".

Chuỗi ngày học trên màn Tra từ của bản thiết kế **không có** dữ liệu demo, vì schema v3 chưa lưu ngày học.

## Nạp dữ liệu

Cài bản debug, mở app một lần, rồi chạy (`adb` nằm trong `<Android SDK>/platform-tools`):

```
adb shell am broadcast -n com.uit.vocabbuilder/.demo.DemoDataReceiver
```

Lệnh in ra kết quả ở dòng `Broadcast completed`:

- `Seeded demo data`: đã nạp. App đang mở sẽ tự cập nhật.
- `Skipped: database is not empty...`: DB đã có dữ liệu nên không thay đổi gì.

Để **xóa hết** từ đã lưu, lịch sử tra và kết quả quiz trên máy rồi nạp lại từ đầu:

```
adb shell am broadcast -n com.uit.vocabbuilder/.demo.DemoDataReceiver --ez reset true
```

## Sửa dữ liệu

Sửa trong `DemoData.kt` (`app/src/debug/java/com/uit/vocabbuilder/demo/`). `DemoSeederTest` kiểm tra các con số ở bảng
trên; đổi số liệu thì sửa cả test và tài liệu này. `DemoSeeder` nạp tất cả trong một transaction, nên lỗi giữa chừng
thì DB giữ nguyên như trước.
