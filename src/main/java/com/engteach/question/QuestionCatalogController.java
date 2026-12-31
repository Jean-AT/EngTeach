package com.engteach.question;

import com.engteach.profile.CareerRole;
import com.engteach.profile.PracticeMode;
import com.engteach.profile.Seniority;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/questions")
public final class QuestionCatalogController {

    private final QuestionCatalogService service;

    public QuestionCatalogController(QuestionCatalogService service) {
        this.service = service;
    }

    @GetMapping
    public QuestionListResponse list(
            @RequestParam(required = false) QuestionCategory category,
            @RequestParam(required = false) CareerRole role,
            @RequestParam(required = false) Seniority seniority,
            @RequestParam(required = false) String technology,
            @RequestParam(required = false) QuestionDifficulty difficulty,
            @RequestParam(required = false) PracticeMode practiceMode) {
        QuestionFilter filter = new QuestionFilter(category, role, seniority, technology, difficulty, practiceMode);
        return new QuestionListResponse(service.findQuestions(filter), null);
    }

    public record QuestionListResponse(List<InterviewQuestion> items, String nextCursor) {}
}
