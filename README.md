# Clinic Appointment Booking API

Hệ thống RESTful API đặt lịch khám bệnh xây dựng bằng Java và Spring Boot. Dự án không tập trung vào giao diện mà đi sâu vào các bài toán cốt lõi ở tầng backend: kiểm tra trùng khung giờ, chống đặt trùng đồng thời (race condition), tính toán khung giờ trống theo ngày, phân quyền theo vai trò và tự động giải phóng các lịch giữ chỗ quá hạn.

## Ảnh chụp minh họa

| Swagger UI | Unit Test & Concurrency Test |
| :---: | :---: |
| ![Swagger UI](docs/swagger-ui.png) | ![Tests Passed](docs/Appointment-Tests-Green.png) |

## Công nghệ sử dụng

- **Ngôn ngữ & Framework:** Java (21), Spring Boot, Spring Web, Spring Data JPA, Spring Validation
- **Bảo mật:** Spring Security, OAuth2 Resource Server (JWT HS256), BCrypt
- **Cơ sở dữ liệu:** PostgreSQL 16 (chạy qua Docker Compose)
- **Tài liệu API & Kiểm thử:** SpringDoc OpenAPI (Swagger UI), JUnit 5, Mockito

## Điểm nhấn kỹ thuật

- **Kiểm tra trùng khung giờ (khoảng nửa mở):** Dùng duy nhất một điều kiện truy vấn (`start_time < :endTime AND end_time > :startTime`) trên các đơn ở trạng thái `PENDING` và `CONFIRMED`. Cách này chặn chính xác mọi kiểu giao nhau (đè đầu, đè đuôi, bao trọn) nhưng vẫn cho phép đặt nối tiếp (ví dụ: `09:00–10:00` rồi `10:00–11:00`). Khi đổi lịch (`PUT`), hệ thống tự loại trừ chính `id` của đơn đang sửa.
- **Chống đặt trùng đồng thời 2 lớp:**
  - *Tầng ứng dụng:* Khóa dòng bản ghi cha `doctors` bằng Pessimistic Write Lock (`SELECT ... FOR UPDATE`) bên trong `@Transactional` để các yêu cầu đặt cùng một bác sĩ vào cùng tích tắc phải xếp hàng xử lý tuần tự.
  - *Tầng cơ sở dữ liệu (tùy chọn):* Bổ sung ràng buộc `EXCLUDE USING gist` (`btree_gist`) của PostgreSQL trên cặp `(doctor_id, tstzrange(start_time, end_time, '[)'))` cho các lịch còn hiệu lực, đồng thời bắt mã lỗi SQL `23P01` để trả về HTTP `409 Conflict`.
- **Tính khung giờ trống động:** Quét danh sách các lịch đã đặt (lưu theo chuẩn UTC `Instant`) trong giờ làm việc `08:00–17:00` (`Asia/Ho_Chi_Minh`) để tự cắt ra các khoảng giờ còn trống theo từng ngày.
- **Tự động hủy lịch giữ chỗ quá hạn:** Lịch mới tạo ở trạng thái `PENDING` và giữ chỗ tạm trong 15 phút (`expires_at`). Tác vụ nền `@Scheduled` chạy mỗi 60 giây để tự chuyển các lịch quá hạn sang `EXPIRED` và trả lại khung giờ trống. Ngoài ra, hàm `confirm()` vẫn kiểm tra trực tiếp `expires_at` để chặn xác nhận trễ ngay cả khi job chưa kịp quét tới.
- **Phân quyền & chuẩn hóa lỗi:** Xác thực JWT không trạng thái (stateless) tách rõ quyền `PATIENT` và `ADMIN`. Bộ xử lý lỗi tập trung `@RestControllerAdvice` trả về JSON thống nhất cho các mã lỗi `400`, `401`, `403`, `404`, `409` mà không làm lộ stack trace.

## Thiết kế cơ sở dữ liệu

```mermaid
erDiagram
    USERS ||--o{ APPOINTMENTS : dat_lich
    DOCTORS ||--o{ APPOINTMENTS : phu_trach

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar role
        timestamptz created_at
    }
    DOCTORS {
        bigint id PK
        varchar full_name
        varchar specialty
        varchar room_number
        boolean is_active
        timestamptz created_at
    }
    APPOINTMENTS {
        bigint id PK
        bigint doctor_id FK
        bigint patient_id FK
        varchar reason
        timestamptz start_time
        timestamptz end_time
        varchar status
        timestamptz expires_at
        timestamptz created_at
        timestamptz updated_at
    }
```

## Quy tắc nghiệp vụ

- Giờ làm việc phòng khám: `08:00–17:00` (giờ Việt Nam `Asia/Ho_Chi_Minh`), dữ liệu trong database lưu theo chuẩn UTC (`Instant`).
- Thời lượng mỗi lượt khám: tối thiểu 30 phút, tối đa 2 tiếng, bắt đầu và kết thúc trong cùng một ngày và không được đặt ở quá khứ.
- Bác sĩ áp dụng xóa mềm (`is_active = false`) thay vì xóa hẳn để giữ nguyên lịch sử khám cũ.
- Vòng đời trạng thái lịch khám: `PENDING` → `CONFIRMED` | `CANCELLED` | `EXPIRED`.

## Danh sách API

| Nhóm | Phương thức & Đường dẫn | Quyền truy cập | Mô tả |
| :--- | :--- | :--- | :--- |
| Kiểm tra | `GET /api/health` | Công khai | Kiểm tra trạng thái server |
| Xác thực | `POST /api/auth/register` | Công khai | Đăng ký tài khoản `PATIENT` và trả về JWT |
| Xác thực | `POST /api/auth/login` | Công khai | Đăng nhập và nhận JWT |
| Bác sĩ | `GET /api/doctors` | Đã đăng nhập | Xem danh sách bác sĩ (lọc theo `specialty`, `activeOnly`) |
| Bác sĩ | `GET /api/doctors/{id}` | Đã đăng nhập | Xem chi tiết một bác sĩ |
| Bác sĩ | `POST /api/doctors` | `ADMIN` | Thêm bác sĩ mới |
| Bác sĩ | `PATCH /api/doctors/{id}` | `ADMIN` | Cập nhật thông tin hoặc tạm khóa bác sĩ |
| Giờ trống | `GET /api/doctors/{id}/available-slots?date=YYYY-MM-DD` | Đã đăng nhập | Lấy các khung giờ còn trống trong ngày |
| Lịch khám | `POST /api/appointments` | Đã đăng nhập | Đặt lịch mới (`PENDING`, giữ chỗ 15 phút) |
| Lịch khám | `GET /api/appointments/my` | Đã đăng nhập | Xem danh sách lịch khám của chính mình |
| Lịch khám | `GET /api/appointments` | `ADMIN` | Xem toàn bộ lịch khám trong hệ thống |
| Lịch khám | `PATCH /api/appointments/{id}/confirm` | Chủ đơn / `ADMIN` | Xác nhận lịch `PENDING` sang `CONFIRMED` |
| Lịch khám | `PUT /api/appointments/{id}` | Chủ đơn / `ADMIN` | Đổi giờ / cập nhật lý do khám |
| Lịch khám | `PATCH /api/appointments/{id}/cancel` | Chủ đơn / `ADMIN` | Hủy lịch khám |

## Hướng dẫn chạy dự án

### 1. Tải mã nguồn

```bash
git clone [https://github.com/baoqn161005-ctrl/clinic-appointment-api.git](https://github.com/baoqn161005-ctrl/clinic-appointment-api.git)
cd clinic-appointment-api
```

### 2. Khởi chạy PostgreSQL

```bash
docker compose up -d
```

Cấu hình mặc định khớp với `src/main/resources/application.properties` (database `clinic_appointment_db`, user `postgres`, mật khẩu `devpassword`, cổng `5432`).

### 3. Chạy ứng dụng

```bash
./mvnw spring-boot:run
```

*(Trên Windows PowerShell/CMD có thể chạy `mvnw.cmd spring-boot:run` hoặc bấm Run trực tiếp file `ClinicAppointmentApiApplication` trong IDE.)*

Mở Swagger UI tại địa chỉ: `http://localhost:8080/swagger-ui/index.html`

### 4. (Tùy chọn) Bật ràng buộc chống trùng giờ ở tầng PostgreSQL

Chạy một lần trên database `clinic_appointment_db` (qua pgAdmin hoặc công cụ SQL):

```sql
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE appointments
ADD CONSTRAINT no_overlapping_appointments
EXCLUDE USING gist (
    doctor_id WITH =,
    tstzrange(start_time, end_time, '[)') WITH &&
)
WHERE (status IN ('PENDING', 'CONFIRMED'));
```

### Tài khoản mẫu (tự động tạo khi khởi chạy lần đầu)

| Vai trò | Email | Mật khẩu |
| :--- | :--- | :--- |
| `ADMIN` | `admin@clinic.local` | `Admin123!` |
| `PATIENT` | `patient1@clinic.local` | `Patient123!` |

Gọi `POST /api/auth/login`, copy chuỗi `accessToken`, bấm nút **Authorize** trên đầu trang Swagger UI rồi dán token vào để thử nghiệm các API cần đăng nhập.

## Chạy kiểm thử tự động

Đảm bảo PostgreSQL đang bật (cần cho bài test đa luồng), sau đó chạy:

```bash
./mvnw test
```

- **`AppointmentServiceTest` (Unit Test):** kiểm tra chặn giờ không hợp lệ, từ chối bác sĩ tạm nghỉ, chặn trùng lịch, tạo đơn `PENDING` và tách khung giờ trống trong ngày.
- **`AppointmentConcurrencyTest` (Concurrency Test):** dùng `ExecutorService` và `CountDownLatch` thả đồng thời 10 luồng đặt cùng một bác sĩ và cùng một khung giờ trên database thật, xác nhận đúng **1 yêu cầu thành công**, **9 yêu cầu bị từ chối với `ConflictException`** và chỉ có **1 dòng dữ liệu** được lưu.