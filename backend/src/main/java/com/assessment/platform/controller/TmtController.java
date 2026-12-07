package com.assessment.platform.controller;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.dto.TmtDtos.*;
import com.assessment.platform.tmt.TmtScoringService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tmt")
public class TmtController {

    private final TmtScoringService tmtScoringService;

    public TmtController(TmtScoringService tmtScoringService) {
        this.tmtScoringService = tmtScoringService;
    }

    @GetMapping("/layouts")
    public List<TmtLayoutDto> getLayouts() {
        return tmtScoringService.getActiveLayouts();
    }

    @PostMapping("/trials")
    public TmtTrialResponse submitTrial(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody SubmitTmtTrialRequest request
    ) {
        return tmtScoringService.recordTrial(principal.id(), request);
    }

    @PostMapping("/attempts/{attemptId}/complete")
    public TmtCompleteResponse completeAttempt(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long attemptId
    ) {
        return tmtScoringService.completeAttempt(principal.id(), attemptId);
    }
}

