package feveid.recruitment.service;

import feveid.recruitment.dto.ApplicationRequest;
import feveid.recruitment.dto.ApplicationResponse;
import feveid.recruitment.dto.ApplicationStatusRequest;
import feveid.recruitment.dto.ApplicationSubmittedResponse;
import feveid.recruitment.dto.ApplicationSummaryResponse;
import feveid.recruitment.enums.ApplicationStatus;

import java.util.List;

public interface RecruitmentApplicationService {
    ApplicationSubmittedResponse submit(ApplicationRequest request);

    // HR/BCN: mọi ban. Trưởng/Phó ban: chỉ ban mình. departmentId, status = null: không lọc
    List<ApplicationSummaryResponse> getApplications(String viewerEmail, Long roundId, Long departmentId,
                                                     ApplicationStatus status);

    ApplicationResponse getApplication(String viewerEmail, Long id);

    ApplicationResponse changeStatus(Long id, ApplicationStatusRequest request);

    CsvExport export(String viewerEmail, Long roundId, Long departmentId, ApplicationStatus status);

    record CsvExport(String fileName, byte[] content) {
    }
}
