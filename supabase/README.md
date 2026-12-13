# Supabase Database Scripts (CoWallet)

Toàn nhóm dùng **chung 1 Supabase Project duy nhất** (không tạo project riêng để đảm bảo test được Realtime 2 máy thật).

## 1. Kết nối App Android tới Supabase chung
1. Mở project `CoWallet` trong Android Studio để tự sinh file `local.properties` (có sẵn `sdk.dir=...`).
2. Thêm 2 dòng sau vào **cuối file** `local.properties` *(giữ nguyên `sdk.dir`, không copy đè và tuyệt đối không commit file này)*:
   ```properties
   SUPABASE_URL=https://<project-ref>.supabase.co
   SUPABASE_ANON_KEY=<anon-public-key-nhom-cung-cap>
   ```
   *(Chỉ dùng khóa `anon public`, không bao giờ dùng `service_role` trong app Android.)*
3. Bấm **File → Sync Project with Gradle Files** (và **Build → Rebuild Project** nếu đã build trước đó) rồi **Run**.

## 2. Truy cập chung Supabase Dashboard
- Trưởng nhóm mời thành viên tại **Organization Settings → Team → Invite** (quyền **Developer**).
- Thành viên xác nhận email mời, đăng nhập https://supabase.com/dashboard để xem **Table Editor**, **SQL Editor**, **Logs** và lấy lại key tại **Project Settings → API**.

## 3. Danh sách file SQL tách theo từng module
Mỗi thành viên chỉ sửa file SQL tương ứng module mình để tránh Git conflict và **không sửa bảng trực tiếp trên Dashboard mà quên cập nhật vào file SQL**:
- `migrations/01_m1_schema.sql` *(TV1 — M1)* — Bảng `profiles`, `wallets`, `saving_goals`, RLS và RPC `transfer_wallet`, `contribute_saving_goal`.
- `migrations/02_m2_schema.sql` *(TV2 — M2)* — Bảng `categories`, `transactions`, RLS, RPC `upsert_transaction_with_wallet` và View/RPC `get_dashboard_summary`.
- `migrations/03_m3_schema.sql` *(TV3 — M3)* — Bảng `groups`, `group_members`, `group_expenses`, `group_expense_splits`, `settlements`, bật Realtime, RLS và RPC `settle_group_debt`.
- `migrations/04_m4_schema.sql` *(TV4 — M4)* — Bảng `budgets` và RLS.
- `seed.sql` *(TV4 — M4)* — Dữ liệu mẫu (2 user, 3 ví, 30 giao dịch, 2 nhóm, 3 ngân sách) để cả nhóm có dữ liệu test ngay từ tuần đầu.
