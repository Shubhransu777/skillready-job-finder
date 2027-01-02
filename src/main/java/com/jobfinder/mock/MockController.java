package com.jobfinder.mock;

import com.jobfinder.auth.CustomUserDetails;
import com.jobfinder.common.Enums.MockSessionStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@Controller
public class MockController {

    private final MockService mockService;

    public MockController(MockService mockService) {
        this.mockService = mockService;
    }

    @PostMapping("/jobs/{jobId}/mock/start")
    public String startMock(
            @PathVariable Long jobId,
            @RequestParam(required = false, defaultValue = "10") int questionCount,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        MockSession session = mockService.startSession(principal.getId(), jobId, questionCount);
        return "redirect:/mock/" + session.getId();
    }

    @GetMapping("/mock/{sessionId}")
    public String takeMock(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model
    ) {
        MockSession session = mockService.getOwnedSession(sessionId, principal.getId());
        if (session.getStatus() == MockSessionStatus.SUBMITTED) {
            return "redirect:/mock/" + sessionId + "/report";
        }
        long remainingSeconds = Math.max(0, Duration.between(Instant.now(), session.getExpiresAt()).getSeconds());
        if (remainingSeconds == 0) {
            mockService.submitSession(sessionId, principal.getId(), Map.of());
            return "redirect:/mock/" + sessionId + "/report";
        }
        List<MockAnswer> answers = mockService.getSessionAnswers(sessionId);
        model.addAttribute("mockSession", session);
        model.addAttribute("answers", answers);
        model.addAttribute("remainingSeconds", remainingSeconds);
        return "mock/session";
    }

    @PostMapping("/mock/{sessionId}/answer")
    @ResponseBody
    public ResponseEntity<Void> saveAnswer(
            @PathVariable Long sessionId,
            @RequestParam Long questionId,
            @RequestParam String option,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        mockService.saveAnswer(sessionId, principal.getId(), questionId, option);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/mock/{sessionId}/submit")
    public String submitMock(
            @PathVariable Long sessionId,
            @RequestParam MultiValueMap<String, String> params,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        Map<Long, String> submitted = new HashMap<>();
        params.forEach((key, values) -> {
            if (key.startsWith("q_") && !values.isEmpty()) {
                try {
                    submitted.put(Long.parseLong(key.substring(2)), values.get(0));
                } catch (NumberFormatException ignored) {
                }
            }
        });
        mockService.submitSession(sessionId, principal.getId(), submitted);
        return "redirect:/mock/" + sessionId + "/report";
    }

    @GetMapping("/mock/{sessionId}/report")
    public String report(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model
    ) {
        MockService.ReadinessReport report = mockService.buildReport(sessionId, principal.getId());
        if (report.session().getStatus() != MockSessionStatus.SUBMITTED) {
            return "redirect:/mock/" + sessionId;
        }
        model.addAttribute("report", report);
        return "mock/report";
    }
}
