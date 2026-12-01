package feveid.dashboard.service;

import feveid.dashboard.dto.ClubDashboardResponse;
import feveid.dashboard.dto.DepartmentDashboardResponse;
import feveid.dashboard.dto.MyDashboardResponse;

// Dashboard & Statistics (requirements.md 10). Mọi con số tính lúc đọc từ dữ liệu sẵn có, không lưu bảng thống kê
public interface DashboardService {
    // Mọi thành viên (email = authentication.getName())
    MyDashboardResponse getMyDashboard(String email);

    // Trưởng/Phó ban xem ban mình; không quản lý ban nào → 403
    DepartmentDashboardResponse getMyDepartmentDashboard(String email);

    // HR/BCN
    ClubDashboardResponse getClubDashboard();
}
