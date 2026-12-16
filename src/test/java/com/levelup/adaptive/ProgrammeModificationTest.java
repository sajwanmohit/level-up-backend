package com.levelup.adaptive;

import static org.junit.jupiter.api.Assertions.*;

import com.levelup.entity.ProgrammeModification;
import com.levelup.entity.ProgrammeModificationStatus;
import com.levelup.entity.TrainingProgramme;
import com.levelup.entity.User;
import com.levelup.entity.ProgrammeStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ProgrammeModificationTest {
    @Test
    void significantModificationRequiresExplicitApproval() {
        User user=new User("Athlete","athlete@example.com");
        TrainingProgramme programme=new TrainingProgramme(
                user,"Adaptive",ProgrammeStatus.DRAFT,7,LocalDate.now(),LocalDate.now().plusWeeks(8),
                8,"{}",null,null);
        ProgrammeModification modification=new ProgrammeModification(
                user,programme,"SIGNIFICANT_REDUCTION","Low adherence",
                "{\"action\":\"REDUCE_VOLUME\"}",true);

        assertEquals(ProgrammeModificationStatus.PENDING,modification.getStatus());
        assertTrue(modification.isRequiresApproval());

        modification.approve();
        modification.apply();

        assertEquals(ProgrammeModificationStatus.APPLIED,modification.getStatus());
        assertNotNull(modification.getResolvedAt());
    }

    @Test
    void rejectedModificationCannotBeApplied() {
        User user=new User("Athlete","athlete@example.com");
        TrainingProgramme programme=new TrainingProgramme(
                user,"Adaptive",ProgrammeStatus.DRAFT,7,LocalDate.now(),LocalDate.now().plusWeeks(8),
                8,"{}",null,null);
        ProgrammeModification modification=new ProgrammeModification(
                user,programme,"SIGNIFICANT_REDUCTION","Low adherence",
                "{\"action\":\"REDUCE_VOLUME\"}",true);

        modification.reject();

        assertEquals(ProgrammeModificationStatus.REJECTED,modification.getStatus());
        assertThrows(IllegalArgumentException.class,modification::apply);
    }
}
