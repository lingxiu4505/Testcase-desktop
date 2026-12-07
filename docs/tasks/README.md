# Bản giao việc cho agent

| File | Mảng | Nhánh | Migration | Đợt |
|---|---|---|---|---|
| [tv1-tai-khoan-du-an.md](tv1-tai-khoan-du-an.md) | Tài khoản, phân quyền, dự án | `feature/tv1` | V10–V19 | 1 |
| [tv2-yeu-cau-ai.md](tv2-yeu-cau-ai.md) | Yêu cầu, sinh Test Case AI | `feature/tv2` | V20–V29 | 1 |
| [tv3-testcase-thuc-thi.md](tv3-testcase-thuc-thi.md) | Test Case, thực thi | `feature/tv3` | V30–V39 | 2 |
| [tv4-bug-bao-cao.md](tv4-bug-bao-cao.md) | Bug, Dashboard, báo cáo | `feature/tv4` | V40–V49 | 2 |

**Thứ tự:** chạy đợt 1 (TV1, TV2) → merge vào `main` → chạy đợt 2 (TV3, TV4) từ `main` mới.

**Cách giao:** mở một phiên agent trên nhánh/worktree tương ứng và gửi:

> Đọc `CLAUDE.md` rồi thực hiện bản giao việc `docs/tasks/<file>.md`.
