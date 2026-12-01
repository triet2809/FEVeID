package feveid.journey.service;

import feveid.journey.dto.JourneyResponse;

// Personal Journey (requirements.md 2.3)
public interface JourneyService {
    // Của chính mình (email = authentication.getName())
    JourneyResponse getMyJourney(String email);

    // HR/BCN xem của một thành viên
    JourneyResponse getMemberJourney(Long memberId);
}
