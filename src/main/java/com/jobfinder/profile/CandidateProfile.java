package com.jobfinder.profile;

import com.jobfinder.auth.User;
import com.jobfinder.common.Enums.EmploymentTypePreference;
import com.jobfinder.common.Enums.SectorPreference;
import com.jobfinder.common.Enums.WorkModePreference;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "candidate_profiles")
public class CandidateProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(length = 160)
    private String headline;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(length = 100)
    private String qualification;

    @Column(length = 120)
    private String specialization;

    @Column(name = "experience_years", nullable = false, precision = 4, scale = 1)
    private BigDecimal experienceYears = BigDecimal.ZERO;

    private Integer age;

    @Column(name = "current_location", length = 120)
    private String currentLocation;

    @Column(name = "preferred_locations", length = 255)
    private String preferredLocations;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_sector", nullable = false, length = 20)
    private SectorPreference preferredSector = SectorPreference.BOTH;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_employment_type", nullable = false, length = 20)
    private EmploymentTypePreference preferredEmploymentType = EmploymentTypePreference.BOTH;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_work_mode", nullable = false, length = 20)
    private WorkModePreference preferredWorkMode = WorkModePreference.ANY;

    @Column(name = "min_expected_salary")
    private Integer minExpectedSalary;

    @Column(name = "resume_filename", length = 255)
    private String resumeFilename;

    @Column(name = "resume_content_type", length = 100)
    private String resumeContentType;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "resume_data", columnDefinition = "BYTEA")
    private byte[] resumeData;

    @Column(name = "resume_uploaded_at")
    private Instant resumeUploadedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getUserId() { return userId; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public BigDecimal getExperienceYears() { return experienceYears; }
    public void setExperienceYears(BigDecimal experienceYears) { this.experienceYears = experienceYears != null ? experienceYears : BigDecimal.ZERO; }
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
    public String getCurrentLocation() { return currentLocation; }
    public void setCurrentLocation(String currentLocation) { this.currentLocation = currentLocation; }
    public String getPreferredLocations() { return preferredLocations; }
    public void setPreferredLocations(String preferredLocations) { this.preferredLocations = preferredLocations; }
    public SectorPreference getPreferredSector() { return preferredSector; }
    public void setPreferredSector(SectorPreference preferredSector) { this.preferredSector = preferredSector != null ? preferredSector : SectorPreference.BOTH; }
    public EmploymentTypePreference getPreferredEmploymentType() { return preferredEmploymentType; }
    public void setPreferredEmploymentType(EmploymentTypePreference preferredEmploymentType) { this.preferredEmploymentType = preferredEmploymentType != null ? preferredEmploymentType : EmploymentTypePreference.BOTH; }
    public WorkModePreference getPreferredWorkMode() { return preferredWorkMode; }
    public void setPreferredWorkMode(WorkModePreference preferredWorkMode) { this.preferredWorkMode = preferredWorkMode != null ? preferredWorkMode : WorkModePreference.ANY; }
    public Integer getMinExpectedSalary() { return minExpectedSalary; }
    public void setMinExpectedSalary(Integer minExpectedSalary) { this.minExpectedSalary = minExpectedSalary; }
    public String getResumeFilename() { return resumeFilename; }
    public void setResumeFilename(String resumeFilename) { this.resumeFilename = resumeFilename; }
    public String getResumeContentType() { return resumeContentType; }
    public void setResumeContentType(String resumeContentType) { this.resumeContentType = resumeContentType; }
    public byte[] getResumeData() { return resumeData; }
    public void setResumeData(byte[] resumeData) { this.resumeData = resumeData; }
    public Instant getResumeUploadedAt() { return resumeUploadedAt; }
    public void setResumeUploadedAt(Instant resumeUploadedAt) { this.resumeUploadedAt = resumeUploadedAt; }
    public boolean hasResume() { return resumeFilename != null && !resumeFilename.isBlank(); }
    public Instant getUpdatedAt() { return updatedAt; }
}
