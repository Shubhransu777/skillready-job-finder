package com.jobfinder.admin;

import com.jobfinder.auth.UserRepository;
import com.jobfinder.common.Enums.Difficulty;
import com.jobfinder.common.Enums.JobStatus;
import com.jobfinder.common.Enums.NotificationStatus;
import com.jobfinder.common.Enums.Role;
import com.jobfinder.common.Enums.SectorScope;
import com.jobfinder.common.Enums.SkillCategory;
import com.jobfinder.job.JobPostingRepository;
import com.jobfinder.job.JobService;
import com.jobfinder.mock.QuestionBank;
import com.jobfinder.mock.QuestionBankRepository;
import com.jobfinder.notification.AlertService;
import com.jobfinder.notification.NotificationOutboxRepository;
import com.jobfinder.profile.Skill;
import com.jobfinder.profile.SkillRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final JobPostingRepository jobRepository;
    private final JobService jobService;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final QuestionBankRepository questionRepository;
    private final NotificationOutboxRepository outboxRepository;
    private final AlertService alertService;

    public AdminController(
            JobPostingRepository jobRepository,
            JobService jobService,
            UserRepository userRepository,
            SkillRepository skillRepository,
            QuestionBankRepository questionRepository,
            NotificationOutboxRepository outboxRepository,
            AlertService alertService
    ) {
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.questionRepository = questionRepository;
        this.outboxRepository = outboxRepository;
        this.alertService = alertService;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("publishedJobs", jobRepository.countByStatus(JobStatus.PUBLISHED));
        model.addAttribute("draftJobs", jobRepository.countByStatus(JobStatus.DRAFT));
        model.addAttribute("seekersCount", userRepository.countByRole(Role.JOB_SEEKER));
        model.addAttribute("questionsCount", questionRepository.countByActiveTrue());
        model.addAttribute("sentEmails", outboxRepository.countByStatus(NotificationStatus.SENT));
        model.addAttribute("failedEmails", outboxRepository.countByStatus(NotificationStatus.FAILED));
        model.addAttribute("jobs", jobRepository.findAllByOrderByCreatedAtDesc());
        return "admin/dashboard";
    }

    @PostMapping("/jobs/{id}/publish")
    public String publishJob(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        jobService.publishJob(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "Job published! Instant skill-matched email alerts have been queued.");
        return "redirect:/admin";
    }

    @PostMapping("/jobs/{id}/close")
    public String closeJob(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        jobService.closeJob(id);
        redirectAttributes.addFlashAttribute("successMessage", "Job marked as CLOSED.");
        return "redirect:/admin";
    }

    @GetMapping("/skills")
    public String skills(Model model) {
        model.addAttribute("skills", skillRepository.findAllByOrderByCategoryAscNameAsc());
        model.addAttribute("categories", SkillCategory.values());
        return "admin/skills";
    }

    @PostMapping("/skills")
    public String addSkill(
            @RequestParam String name,
            @RequestParam SkillCategory category,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        if (skillRepository.findByNameIgnoreCase(name.trim()).isPresent()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Skill already exists.");
        } else {
            skillRepository.save(new Skill(name.trim(), category, description));
            redirectAttributes.addFlashAttribute("successMessage", "Skill added.");
        }
        return "redirect:/admin/skills";
    }

    @GetMapping("/questions")
    public String questions(Model model) {
        model.addAttribute("questions", questionRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("skills", skillRepository.findAllByOrderByCategoryAscNameAsc());
        model.addAttribute("sectorScopes", SectorScope.values());
        model.addAttribute("difficulties", Difficulty.values());
        return "admin/questions";
    }

    @PostMapping("/questions")
    public String addQuestion(
            @RequestParam Long skillId,
            @RequestParam SectorScope sectorScope,
            @RequestParam Difficulty difficulty,
            @RequestParam String questionText,
            @RequestParam String optionA,
            @RequestParam String optionB,
            @RequestParam String optionC,
            @RequestParam String optionD,
            @RequestParam String correctOption,
            @RequestParam(required = false) String explanation,
            RedirectAttributes redirectAttributes
    ) {
        Skill skill = skillRepository.findById(skillId).orElseThrow();
        QuestionBank q = new QuestionBank();
        q.setSkill(skill);
        q.setSectorScope(sectorScope);
        q.setDifficulty(difficulty);
        q.setQuestionText(questionText);
        q.setOptionA(optionA);
        q.setOptionB(optionB);
        q.setOptionC(optionC);
        q.setOptionD(optionD);
        q.setCorrectOption(correctOption);
        q.setExplanation(explanation);
        q.setActive(true);
        questionRepository.save(q);
        redirectAttributes.addFlashAttribute("successMessage", "Mock question added to question bank.");
        return "redirect:/admin/questions";
    }

    @GetMapping("/alerts")
    public String outbox(Model model) {
        model.addAttribute("outbox", outboxRepository.findAllWithDetails());
        return "admin/alerts";
    }

    @PostMapping("/alerts/{id}/retry")
    public String retryAlert(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        boolean ok = alertService.retryOutboxItem(id);
        redirectAttributes.addFlashAttribute(ok ? "successMessage" : "errorMessage",
                ok ? "Alert re-sent successfully." : "Retry failed — inspect error column.");
        return "redirect:/admin/alerts";
    }
}
