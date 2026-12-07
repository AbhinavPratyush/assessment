package com.assessment.platform.tmt;

import com.assessment.platform.domain.Student;
import com.assessment.platform.domain.TmtNorm;
import com.assessment.platform.repository.TmtNormRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TmtNormsServiceTest {

    @Mock
    private TmtNormRepository tmtNormRepository;

    private TmtNormsService normsService;

    @BeforeEach
    void setUp() {
        normsService = new TmtNormsService(tmtNormRepository);
    }

    @Test
    void returnsUnavailableWhenNormsMissingOrSampleUnder30() {
        Student student = new Student();
        student.setDob(LocalDate.now().minusYears(15));

        TmtNorm under30A = new TmtNorm();
        under30A.setAgeYears(15);
        under30A.setMetric("time_A");
        under30A.setMean(38.0);
        under30A.setSd(8.0);
        under30A.setN(29);

        TmtNorm under30B = new TmtNorm();
        under30B.setAgeYears(15);
        under30B.setMetric("time_B");
        under30B.setMean(85.0);
        under30B.setSd(15.0);
        under30B.setN(29);

        when(tmtNormRepository.findByAgeYearsOrderByImportedAtDesc(15)).thenReturn(List.of(under30A, under30B));

        var eval = normsService.evaluateForStudent(student, 40.0, 90.0);
        assertThat(eval.normsAvailable()).isFalse();
        assertThat(eval.note()).contains("once age norms are available");
    }

    @Test
    void computesLogZScoreAndBandWhenSampleAtLeast30() {
        Student student = new Student();
        student.setDob(LocalDate.now().minusYears(14));

        TmtNorm normA = new TmtNorm();
        normA.setAgeYears(14);
        normA.setMetric("time_A");
        normA.setScale("log");
        normA.setMean(Math.log(40.0));
        normA.setSd(0.25);
        normA.setN(35);
        normA.setSource("Pilot 2026");
        normA.setVersion("v1");

        TmtNorm normB = new TmtNorm();
        normB.setAgeYears(14);
        normB.setMetric("time_B");
        normB.setScale("log");
        normB.setMean(Math.log(90.0));
        normB.setSd(0.25);
        normB.setN(32);
        normB.setSource("Pilot 2026");
        normB.setVersion("v1");

        when(tmtNormRepository.findByAgeYearsOrderByImportedAtDesc(14)).thenReturn(List.of(normA, normB));

        var eval = normsService.evaluateForStudent(student, 40.0, 90.0);
        assertThat(eval.normsAvailable()).isTrue();
        assertThat(eval.band()).isEqualTo("TYPICAL");
        assertThat(eval.zScoreA()).isEqualTo(0.0);
        assertThat(eval.zScoreB()).isEqualTo(0.0);
        assertThat(eval.sampleSizeN()).isEqualTo(32);
    }

    @Test
    void parsesCsvNormsImportCorrectly() {
        String csv = """
                age_years,metric,mean,sd,n,scale,source,version
                13,time_A,42.5,9.1,34,raw,"Pilot Dec 2026",v1
                13,time_B,95.2,18.4,34,raw,"Pilot Dec 2026",v1
                """;
        when(tmtNormRepository.save(any(TmtNorm.class))).thenAnswer(inv -> inv.getArgument(0));
        int count = normsService.importCsv(csv);
        assertThat(count).isEqualTo(2);
        verify(tmtNormRepository, times(2)).save(any(TmtNorm.class));
    }
}

