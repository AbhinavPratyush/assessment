package com.assessment.platform.tmt;

import com.assessment.platform.domain.Student;
import com.assessment.platform.domain.TmtNorm;
import com.assessment.platform.dto.TmtDtos.TmtNormAgeCoverageDto;
import com.assessment.platform.dto.TmtDtos.TmtNormEvaluation;
import com.assessment.platform.dto.TmtDtos.TmtNormRowDto;
import com.assessment.platform.repository.TmtNormRepository;
import com.assessment.platform.service.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TmtNormsService {

    public static final int MIN_SAMPLE_SIZE_N = 30;
    private static final Set<String> VALID_METRICS = Set.of(
            "time_A", "time_B", "B_minus_A", "B_over_A", "errors_A", "errors_B"
    );
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final TmtNormRepository tmtNormRepository;

    public TmtNormsService(TmtNormRepository tmtNormRepository) {
        this.tmtNormRepository = tmtNormRepository;
    }

    @Transactional
    public int importCsv(String csvContent) {
        if (csvContent == null || csvContent.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Empty CSV", "EMPTY_NORMS_CSV", "CSV content is empty.");
        }

        int imported = 0;
        try (BufferedReader reader = new BufferedReader(new StringReader(csvContent))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid CSV", "INVALID_NORMS_CSV", "Missing CSV header row.");
            }
            List<String> headers = parseCsvLine(headerLine).stream().map(String::trim).toList();
            Map<String, Integer> col = new HashMap<>();
            for (int i = 0; i < headers.size(); i++) {
                col.put(headers.get(i), i);
            }
            for (String required : List.of("age_years", "metric", "mean", "sd", "n", "source", "version")) {
                if (!col.containsKey(required)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Missing CSV Column", "MISSING_CSV_COLUMN",
                            "CSV must include column: " + required);
                }
            }

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                List<String> cells = parseCsvLine(line);
                int ageYears = Integer.parseInt(cells.get(col.get("age_years")).trim());
                if (ageYears < 13 || ageYears > 17) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Age", "INVALID_AGE_YEARS",
                            "age_years must be between 13 and 17: " + ageYears);
                }
                String metric = cells.get(col.get("metric")).trim();
                if (!VALID_METRICS.contains(metric)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Metric", "INVALID_METRIC",
                            "Unsupported metric: " + metric);
                }
                double mean = Double.parseDouble(cells.get(col.get("mean")).trim());
                double sd = Double.parseDouble(cells.get(col.get("sd")).trim());
                int n = Integer.parseInt(cells.get(col.get("n")).trim());
                if (sd <= 0 || n < 1) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Norm Values", "INVALID_NORM_VALUES",
                            "sd must be > 0 and n must be >= 1.");
                }
                String scale = col.containsKey("scale") && cells.size() > col.get("scale")
                        ? cells.get(col.get("scale")).trim().toLowerCase(Locale.ROOT)
                        : "raw";
                if (!scale.equals("raw") && !scale.equals("log")) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Scale", "INVALID_SCALE",
                            "scale must be 'raw' or 'log'.");
                }
                String source = cells.get(col.get("source")).trim();
                String version = cells.get(col.get("version")).trim();

                TmtNorm norm = tmtNormRepository.findByAgeYearsAndMetricAndVersion(ageYears, metric, version)
                        .orElseGet(TmtNorm::new);
                norm.setAgeYears(ageYears);
                norm.setMetric(metric);
                norm.setMean(mean);
                norm.setSd(sd);
                norm.setN(n);
                norm.setScale(scale);
                norm.setSource(source);
                norm.setVersion(version);
                norm.setImportedAt(Instant.now());
                tmtNormRepository.save(norm);
                imported++;
            }
        } catch (IOException | NumberFormatException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Malformed CSV", "MALFORMED_NORMS_CSV",
                    "Failed to parse TMT norms CSV: " + e.getMessage());
        }
        return imported;
    }

    @Transactional(readOnly = true)
    public TmtNormEvaluation evaluateForStudent(Student student, double timeASec, double timeBSec) {
        if (student.getDob() == null) {
            return unavailable(null, null);
        }
        int age = Period.between(student.getDob(), LocalDate.now(IST)).getYears();
        if (age < 13 || age > 17) {
            return unavailable(age, null);
        }

        List<TmtNorm> ageNorms = tmtNormRepository.findByAgeYearsOrderByImportedAtDesc(age);
        Optional<TmtNorm> normA = ageNorms.stream().filter(n -> "time_A".equals(n.getMetric()) && n.getN() >= MIN_SAMPLE_SIZE_N).findFirst();
        Optional<TmtNorm> normB = ageNorms.stream().filter(n -> "time_B".equals(n.getMetric()) && n.getN() >= MIN_SAMPLE_SIZE_N).findFirst();

        if (normA.isEmpty() || normB.isEmpty()) {
            Integer maxN = ageNorms.stream().map(TmtNorm::getN).max(Integer::compareTo).orElse(0);
            return unavailable(age, maxN);
        }

        double zA = computeZ(timeASec, normA.get());
        double zB = computeZ(timeBSec, normB.get());

        // Faster (lower) times produce negative z-score -> "above" typical speed.
        String band;
        if (zB < -1.0) {
            band = "ABOVE_TYPICAL";
        } else if (zB > 1.0) {
            band = "BELOW_TYPICAL";
        } else {
            band = "TYPICAL";
        }

        return new TmtNormEvaluation(
                true,
                age,
                Math.min(normA.get().getN(), normB.get().getN()),
                band,
                Math.round(zA * 100.0) / 100.0,
                Math.round(zB * 100.0) / 100.0,
                "Norms applied (n >= 30) from " + normB.get().getSource() + " (" + normB.get().getVersion() + ")."
        );
    }

    @Transactional(readOnly = true)
    public List<TmtNormAgeCoverageDto> getCoverageSummary() {
        List<TmtNorm> all = tmtNormRepository.findAllByOrderByAgeYearsAscMetricAsc();
        Map<Integer, List<TmtNorm>> byAge = all.stream().collect(Collectors.groupingBy(TmtNorm::getAgeYears));
        List<TmtNormAgeCoverageDto> summary = new ArrayList<>();
        for (int age = 13; age <= 17; age++) {
            List<TmtNorm> rows = byAge.getOrDefault(age, List.of());
            int minN = rows.stream().mapToInt(TmtNorm::getN).min().orElse(0);
            boolean hasA = rows.stream().anyMatch(r -> "time_A".equals(r.getMetric()) && r.getN() >= MIN_SAMPLE_SIZE_N);
            boolean hasB = rows.stream().anyMatch(r -> "time_B".equals(r.getMetric()) && r.getN() >= MIN_SAMPLE_SIZE_N);
            List<Map<String, Object>> metrics = rows.stream().map(r -> Map.<String, Object>of(
                    "metric", r.getMetric(),
                    "mean", r.getMean(),
                    "sd", r.getSd(),
                    "n", r.getN(),
                    "scale", r.getScale(),
                    "version", r.getVersion(),
                    "source", r.getSource()
            )).toList();
            summary.add(new TmtNormAgeCoverageDto(age, minN, hasA && hasB, metrics));
        }
        return summary;
    }

    @Transactional(readOnly = true)
    public List<TmtNormRowDto> listAll() {
        return tmtNormRepository.findAllByOrderByAgeYearsAscMetricAsc().stream()
                .map(n -> new TmtNormRowDto(n.getId(), n.getAgeYears(), n.getMetric(), n.getMean(), n.getSd(), n.getN(), n.getScale(), n.getSource(), n.getVersion()))
                .toList();
    }

    private double computeZ(double rawSeconds, TmtNorm norm) {
        double value = "log".equalsIgnoreCase(norm.getScale()) ? Math.log(Math.max(0.01, rawSeconds)) : rawSeconds;
        return (value - norm.getMean()) / norm.getSd();
    }

    private TmtNormEvaluation unavailable(Integer age, Integer currentN) {
        return new TmtNormEvaluation(
                false,
                age,
                currentN,
                null,
                null,
                null,
                "Typical range for your age will appear once age norms are available"
        );
    }

    private List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        out.add(sb.toString());
        return out;
    }
}

