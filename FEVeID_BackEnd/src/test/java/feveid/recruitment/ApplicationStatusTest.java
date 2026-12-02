package feveid.recruitment;

import feveid.recruitment.enums.ApplicationStatus;
import org.junit.jupiter.api.Test;

import static feveid.recruitment.enums.ApplicationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class ApplicationStatusTest {

    @Test
    void forwardOnly_canSkip_canRejectBeforeResult() {
        assertThat(APPLIED.canMoveTo(SCREENING)).isTrue();
        assertThat(APPLIED.canMoveTo(INTERVIEW)).isTrue();
        assertThat(APPLIED.canMoveTo(PASSED)).isTrue();
        assertThat(APPLIED.canMoveTo(REJECTED)).isTrue();
        assertThat(INTERVIEW.canMoveTo(REJECTED)).isTrue();

        assertThat(INTERVIEW.canMoveTo(SCREENING)).isFalse();
        assertThat(SCREENING.canMoveTo(APPLIED)).isFalse();
        assertThat(SCREENING.canMoveTo(SCREENING)).isFalse();
    }

    @Test
    void resultIsFinal() {
        for (ApplicationStatus target : ApplicationStatus.values()) {
            assertThat(PASSED.canMoveTo(target)).isFalse();
            assertThat(REJECTED.canMoveTo(target)).isFalse();
        }
    }
}
