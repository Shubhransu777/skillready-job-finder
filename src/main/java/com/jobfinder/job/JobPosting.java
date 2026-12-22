package com.jobfinder.job;

import com.jobfinder.auth.User;
import com.jobfinder.common.Enums.EmploymentType;
import com.jobfinder.common.Enums.JobStatus;
import com.jobfinder.common.Enums.Sector;
import com.jobfinder.common.Enums.WorkMode;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "job_postings")
public class JobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "posted_by_id")
    private User postedBy;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 160)
    private String organization;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Sector sector;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", nullable = false, length = 20)
    private WorkMode workMode = WorkMode.ONSITE;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(name = "contract_duration_months")
    private Integer contractDurationMonths;

    @Column(name = "is_renewable")
    private Boolean renewable = false;

    @Column(length = 160)
    private String department;

    @Column(name = "notification_number", length = 100)
    private String notificationNumber;

    @Column(name = "exam_name", length = 160)
    private String examName;

    @Column(name = "age_limit_min")
    private Integer ageLimitMin;

    @Column(name = "age_limit_max")
    private Integer ageLimitMax;

    @Column(name = "application_fee", length = 80)
    private String applicationFee;

    @Column(name = "reservation_notes", length = 255)
    private String reservationNotes;

    @Column(name = "qualification_min", length = 100)
    private String qualificationMin;

    @Column(name = "experience_min", nullable = false, precision = 4, scale = 1)
    private BigDecimal experienceMin = BigDecimal.ZERO;

    @Column(name = "experience_max", precision = 4, scale = 1)
    private BigDecimal experienceMax;

    @Column(name = "salary_min")
    private Integer salaryMin;

    @Column(name = "salary_max")
    private Integer salaryMax;

    @Column(name = "salary_display", length = 120)
    private String salaryDisplay;

    private Integer vacancies;

    private LocalDate deadline;

    @Column(name = "apply_url", length = 500)
    private String applyUrl;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String responsibilities;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status = JobStatus.DRAFT;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<JobSkill> skills = new ArrayList<>();

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getPostedBy() { return postedBy; }
    public void setPostedBy(User postedBy) { this.postedBy = postedBy; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getOrganization() { return organization; }
    public void setOrganization(String organization) { this.organization = organization; }
    public Sector getSector() { return sector; }
    public void setSector(Sector sector) { this.sector = sector; }
    public EmploymentType getEmploymentType() { return employmentType; }
    public void setEmploymentType(EmploymentType employmentType) { this.employmentType = employmentType; }
    public WorkMode getWorkMode() { return workMode; }
    public void setWorkMode(WorkMode workMode) { this.workMode = workMode != null ? workMode : WorkMode.ONSITE; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Integer getContractDurationMonths() { return contractDurationMonths; }
    public void setContractDurationMonths(Integer contractDurationMonths) { this.contractDurationMonths = contractDurationMonths; }
    public Boolean getRenewable() { return renewable; }
    public void setRenewable(Boolean renewable) { this.renewable = renewable != null ? renewable : false; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getNotificationNumber() { return notificationNumber; }
    public void setNotificationNumber(String notificationNumber) { this.notificationNumber = notificationNumber; }
    public String getExamName() { return examName; }
    public void setExamName(String examName) { this.examName = examName; }
    public Integer getAgeLimitMin() { return ageLimitMin; }
    public void setAgeLimitMin(Integer ageLimitMin) { this.ageLimitMin = ageLimitMin; }
    public Integer getAgeLimitMax() { return ageLimitMax; }
    public void setAgeLimitMax(Integer ageLimitMax) { this.ageLimitMax = ageLimitMax; }
    public String getApplicationFee() { return applicationFee; }
    public void setApplicationFee(String applicationFee) { this.applicationFee = applicationFee; }
    public String getReservationNotes() { return reservationNotes; }
    public void setReservationNotes(String reservationNotes) { this.reservationNotes = reservationNotes; }
    public String getQualificationMin() { return qualificationMin; }
    public void setQualificationMin(String qualificationMin) { this.qualificationMin = qualificationMin; }
    public BigDecimal getExperienceMin() { return experienceMin; }
    public void setExperienceMin(BigDecimal experienceMin) { this.experienceMin = experienceMin != null ? experienceMin : BigDecimal.ZERO; }
    public BigDecimal getExperienceMax() { return experienceMax; }
    public void setExperienceMax(BigDecimal experienceMax) { this.experienceMax = experienceMax; }
    public Integer getSalaryMin() { return salaryMin; }
    public void setSalaryMin(Integer salaryMin) { this.salaryMin = salaryMin; }
    public Integer getSalaryMax() { return salaryMax; }
    public void setSalaryMax(Integer salaryMax) { this.salaryMax = salaryMax; }
    public String getSalaryDisplay() { return salaryDisplay; }
    public void setSalaryDisplay(String salaryDisplay) { this.salaryDisplay = salaryDisplay; }
    public Integer getVacancies() { return vacancies; }
    public void setVacancies(Integer vacancies) { this.vacancies = vacancies; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getApplyUrl() { return applyUrl; }
    public void setApplyUrl(String applyUrl) { this.applyUrl = applyUrl; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getResponsibilities() { return responsibilities; }
    public void setResponsibilities(String responsibilities) { this.responsibilities = responsibilities; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<JobSkill> getSkills() { return skills; }
}
