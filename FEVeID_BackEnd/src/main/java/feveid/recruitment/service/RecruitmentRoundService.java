package feveid.recruitment.service;

import feveid.recruitment.dto.PublicRoundResponse;
import feveid.recruitment.dto.RoundOpenRequest;
import feveid.recruitment.dto.RoundRequest;
import feveid.recruitment.dto.RoundResponse;

import java.util.List;
import java.util.Optional;

public interface RecruitmentRoundService {
    List<RoundResponse> getRounds();

    RoundResponse getRound(Long id);

    RoundResponse create(RoundRequest request);

    RoundResponse update(Long id, RoundRequest request);

    RoundResponse changeOpen(Long id, RoundOpenRequest request);

    void delete(Long id);

    // Trang công khai: đợt HR đang mở (kể cả chưa tới giờ / đã quá giờ nhận đơn). Không có -> rỗng
    Optional<PublicRoundResponse> getOpenRound();
}
