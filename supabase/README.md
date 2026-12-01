# Supabase Database Scripts (CoWallet)

Thư mục này lưu các file SQL dùng chung của cả nhóm để đồng bộ cấu trúc database trên Supabase:
- `migrations/001_schema.sql` — Tạo 11 bảng (`profiles`, `wallets`, `saving_goals`, `categories`, `transactions`, `budgets`, `groups`, `group_members`, `group_expenses`, `group_expense_splits`, `settlements`) và các Index.
- `migrations/002_rls_policies.sql` — Cấu hình Row Level Security (RLS) cho từng bảng.
- `migrations/003_rpc_functions.sql` — Các hàm PostgreSQL xử lý atomic (`transfer_wallet`, `upsert_transaction_with_wallet`, `settle_group_debt`).
- `seed.sql` — Dữ liệu mẫu cho nhóm test sớm M2 & M4.
