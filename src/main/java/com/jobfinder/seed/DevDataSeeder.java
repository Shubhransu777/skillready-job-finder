package com.jobfinder.seed;

import com.jobfinder.auth.User;
import com.jobfinder.auth.UserRepository;
import com.jobfinder.common.Enums.*;
import com.jobfinder.common.TokenUtil;
import com.jobfinder.config.AppProperties;
import com.jobfinder.job.JobPosting;
import com.jobfinder.job.JobPostingRepository;
import com.jobfinder.job.JobSkill;
import com.jobfinder.job.JobSkillRepository;
import com.jobfinder.mock.QuestionBank;
import com.jobfinder.mock.QuestionBankRepository;
import com.jobfinder.notification.AlertPreference;
import com.jobfinder.notification.AlertPreferenceRepository;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.CandidateProfileRepository;
import com.jobfinder.profile.Skill;
import com.jobfinder.profile.SkillRepository;
import com.jobfinder.profile.UserSkill;
import com.jobfinder.profile.UserSkillRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final CandidateProfileRepository profileRepository;
    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final AlertPreferenceRepository alertPreferenceRepository;
    private final JobPostingRepository jobRepository;
    private final JobSkillRepository jobSkillRepository;
    private final QuestionBankRepository questionRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(
            AppProperties appProperties,
            UserRepository userRepository,
            CandidateProfileRepository profileRepository,
            SkillRepository skillRepository,
            UserSkillRepository userSkillRepository,
            AlertPreferenceRepository alertPreferenceRepository,
            JobPostingRepository jobRepository,
            JobSkillRepository jobSkillRepository,
            QuestionBankRepository questionRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.skillRepository = skillRepository;
        this.userSkillRepository = userSkillRepository;
        this.alertPreferenceRepository = alertPreferenceRepository;
        this.jobRepository = jobRepository;
        this.jobSkillRepository = jobSkillRepository;
        this.questionRepository = questionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.seed().enabled() || userRepository.count() > 0) {
            return;
        }
        log.info("Seeding SkillReady Job Finder sample data...");

        // 1. Demo Users
        User admin = createUser("admin@skillready.local", "Admin@1234", "Portal Admin", Role.ADMIN);
        User recruiter = createUser("recruiter@skillready.local", "Recruiter@1234", "TechCorp Hiring", Role.RECRUITER);
        User seeker = createUser("seeker@skillready.local", "Seeker@1234", "Aarav Sharma", Role.JOB_SEEKER);

        // 2. Skills Taxonomy
        Map<String, Skill> s = new HashMap<>();
        s.put("Java", addSkill("Java", SkillCategory.TECH, "Core Java, OOP, concurrency, streams"));
        s.put("Spring Boot", addSkill("Spring Boot", SkillCategory.TECH, "REST APIs, Spring Security, JPA"));
        s.put("SQL", addSkill("SQL", SkillCategory.TECH, "PostgreSQL, joins, indexing, transactions"));
        s.put("JavaScript", addSkill("JavaScript", SkillCategory.TECH, "ES6+, DOM, async/await"));
        s.put("Python", addSkill("Python", SkillCategory.TECH, "Scripting, data analysis, automation"));
        s.put("Cloud & Docker", addSkill("Cloud & Docker", SkillCategory.TECH, "Containers, CI/CD, Linux"));
        s.put("Data Analysis", addSkill("Data Analysis", SkillCategory.FINANCE, "Excel, dashboards, KPIs"));
        s.put("Quantitative Aptitude", addSkill("Quantitative Aptitude", SkillCategory.APTITUDE, "Percentages, ratios, algebra"));
        s.put("Logical Reasoning", addSkill("Logical Reasoning", SkillCategory.APTITUDE, "Puzzles, syllogisms, series"));
        s.put("General Knowledge", addSkill("General Knowledge", SkillCategory.GOVT_GK, "Current affairs, static GK, history"));
        s.put("Indian Polity", addSkill("Indian Polity", SkillCategory.GOVT_GK, "Constitution, governance, parliament"));
        s.put("Accounting", addSkill("Accounting", SkillCategory.FINANCE, "Balance sheet, taxation, auditing"));
        s.put("Project Management", addSkill("Project Management", SkillCategory.MANAGEMENT, "Agile, budgeting, stakeholder mgmt"));
        s.put("Communication", addSkill("Communication", SkillCategory.LANGUAGE, "Written, verbal, presentation"));
        s.put("Electrical Engineering", addSkill("Electrical Engineering", SkillCategory.CORE_ENG, "Circuits, power systems, machines"));
        s.put("Civil Engineering", addSkill("Civil Engineering", SkillCategory.CORE_ENG, "Structures, surveying, estimation"));

        // 3. Seeker Profile & Skills
        CandidateProfile cp = new CandidateProfile();
        cp.setUser(seeker);
        cp.setHeadline("B.Tech CS Graduate | Java & Govt Exam Aspirant");
        cp.setSummary("Passionate about backend engineering with Spring Boot and preparing for technical & central government exams.");
        cp.setQualification("B.TECH / B.E.");
        cp.setSpecialization("Computer Science");
        cp.setExperienceYears(BigDecimal.valueOf(1.5));
        cp.setAge(24);
        cp.setCurrentLocation("Bengaluru");
        cp.setPreferredLocations("Bengaluru, Hyderabad, Delhi, Pan India");
        cp.setPreferredSector(SectorPreference.BOTH);
        cp.setPreferredEmploymentType(EmploymentTypePreference.BOTH);
        cp.setPreferredWorkMode(WorkModePreference.ANY);
        cp.setMinExpectedSalary(500000);
        profileRepository.save(cp);

        userSkillRepository.save(new UserSkill(seeker, s.get("Java"), Proficiency.ADVANCED));
        userSkillRepository.save(new UserSkill(seeker, s.get("Spring Boot"), Proficiency.INTERMEDIATE));
        userSkillRepository.save(new UserSkill(seeker, s.get("SQL"), Proficiency.INTERMEDIATE));
        userSkillRepository.save(new UserSkill(seeker, s.get("Quantitative Aptitude"), Proficiency.INTERMEDIATE));
        userSkillRepository.save(new UserSkill(seeker, s.get("Logical Reasoning"), Proficiency.BEGINNER));
        userSkillRepository.save(new UserSkill(seeker, s.get("Communication"), Proficiency.INTERMEDIATE));

        // 4. Jobs across all 4 quadrants: Govt/Private x Permanent/Contractual
        // Govt + Permanent
        createJob(admin, "Scientist-B (Software Engineering)", "National Informatics Centre (NIC)",
                Sector.GOVERNMENT, EmploymentType.PERMANENT, WorkMode.ONSITE, "New Delhi / Pan India",
                null, false, "Ministry of Electronics & IT", "NIC/ST/2026/01", "NIC Scientist-B Exam",
                21, 30, "₹800 (Exempt for SC/ST/Women)", "Reservation as per Central Govt norms",
                "B.TECH / B.E.", 0, 5, 1100000, 1800000, "Pay Level 10 (₹56,100–₹1,77,500 + DA)", 120,
                LocalDate.now().plusDays(35), "https://recruitment.nic.in",
                "Design, build, and secure national e-governance platforms, APIs, and citizen databases.",
                "Develop Java/Spring microservices, review SQL performance, support security audits.",
                new Skill[]{s.get("Java"), s.get("Spring Boot"), s.get("SQL"), s.get("Indian Polity")},
                new Skill[]{s.get("Cloud & Docker"), s.get("General Knowledge")});

        createJob(admin, "Assistant Section Officer (ASO)", "Staff Selection Commission (SSC)",
                Sector.GOVERNMENT, EmploymentType.PERMANENT, WorkMode.ONSITE, "New Delhi / Pan India",
                null, false, "Central Secretariat Service", "SSC/CGL/2026/04", "SSC CGL Tier I & II",
                20, 30, "₹100 (Exempt for Women/SC/ST)", "Age relaxation applicable per category",
                "GRADUATE", 0, null, 750000, 1300000, "Pay Level 7 (₹44,900–₹1,42,400 + Allowances)", 450,
                LocalDate.now().plusDays(28), "https://ssc.gov.in",
                "Coordinate policy drafting, inter-ministerial notes, and administrative workflows across ministries.",
                "Draft office memos, analyze data reports, manage files and compliance.",
                new Skill[]{s.get("Quantitative Aptitude"), s.get("Logical Reasoning"), s.get("General Knowledge"), s.get("Indian Polity")},
                new Skill[]{s.get("Communication"), s.get("Data Analysis")});

        // Govt + Contractual
        createJob(admin, "Digital India IT Consultant (Java)", "National e-Governance Division (NeGD)",
                Sector.GOVERNMENT, EmploymentType.CONTRACTUAL, WorkMode.HYBRID, "New Delhi",
                24, true, "MeitY — Digital India Corp", "DIC/NeGD/2026/12", null,
                22, 35, "No Fee", "Open to all eligible Indian citizens",
                "B.TECH / B.E.", 1, 6, 900000, 1500000, "₹75,000 – ₹1,25,000 / month (Consolidated)", 18,
                LocalDate.now().plusDays(20), "https://dic.gov.in",
                "Contractual consulting assignment to modernize state citizen portals and DigiLocker integrations.",
                "Build Spring Boot REST services, optimize PostgreSQL queries, coordinate with state teams.",
                new Skill[]{s.get("Java"), s.get("Spring Boot"), s.get("SQL"), s.get("Communication")},
                new Skill[]{s.get("Cloud & Docker"), s.get("Project Management")});

        createJob(admin, "Junior Engineer (Civil) — Contract", "State Smart City Mission Cell",
                Sector.GOVERNMENT, EmploymentType.CONTRACTUAL, WorkMode.ONSITE, "Bhubaneswar",
                12, true, "Urban Development Dept", "SCM/2026/09", null,
                21, 38, "₹300", "As per state contractual recruitment rules",
                "DIPLOMA", 1, 5, 420000, 600000, "₹35,000 – ₹50,000 / month", 24,
                LocalDate.now().plusDays(18), "https://smartcities.gov.in",
                "Supervise urban infrastructure, drainage, and road modernization packages under the Smart City Mission.",
                "Prepare BOQs, inspect site quality, track contractor milestones.",
                new Skill[]{s.get("Civil Engineering"), s.get("Project Management"), s.get("Quantitative Aptitude")},
                new Skill[]{s.get("Communication")});

        // Private + Permanent
        createJob(recruiter, "Backend Engineer (Java / Spring Boot)", "TechCorp Solutions Pvt Ltd",
                Sector.PRIVATE, EmploymentType.PERMANENT, WorkMode.HYBRID, "Bengaluru",
                null, false, "Platform Engineering", null, null,
                null, null, null, null,
                "B.TECH / B.E.", 1, 4, 900000, 1600000, "₹9L – ₹16L LPA + Health Insurance", 6,
                LocalDate.now().plusDays(40), "https://careers.example.com/java-backend",
                "Build high-throughput fintech microservices using Java 21/25, Spring Boot, and PostgreSQL.",
                "Own API design, write JUnit tests, monitor latency, collaborate with frontend engineers.",
                new Skill[]{s.get("Java"), s.get("Spring Boot"), s.get("SQL")},
                new Skill[]{s.get("Cloud & Docker"), s.get("Communication")});

        createJob(recruiter, "Full Stack Web Developer", "BrightPath EdTech",
                Sector.PRIVATE, EmploymentType.PERMANENT, WorkMode.REMOTE, "Remote (India)",
                null, false, "Product Engineering", null, null,
                null, null, null, null,
                "GRADUATE", 1, 3, 700000, 1200000, "₹7L – ₹12L LPA + Remote Allowance", 4,
                LocalDate.now().plusDays(30), "https://careers.example.com/fullstack",
                "Work on student mock-testing experiences, responsive dashboards, and scalable APIs.",
                "Build interactive UI flows, maintain SQL schemas, optimize page loads.",
                new Skill[]{s.get("JavaScript"), s.get("Java"), s.get("SQL")},
                new Skill[]{s.get("Spring Boot"), s.get("Communication")});

        // Private + Contractual
        createJob(recruiter, "Cloud & DevOps Specialist (12m Contract)", "Vertex Cloud Systems",
                Sector.PRIVATE, EmploymentType.CONTRACTUAL, WorkMode.REMOTE, "Hyderabad / Remote",
                12, true, "Infrastructure & SRE", null, null,
                null, null, null, null,
                "B.TECH / B.E.", 2, 6, 1200000, 1800000, "₹1,00,000 – ₹1,50,000 / month", 3,
                LocalDate.now().plusDays(15), "https://careers.example.com/devops-contract",
                "Automate CI/CD pipelines, containerized Spring services, and database backups for enterprise clients.",
                "Manage Docker images, GitHub Actions, observability dashboards, and security patching.",
                new Skill[]{s.get("Cloud & Docker"), s.get("SQL"), s.get("Python")},
                new Skill[]{s.get("Java"), s.get("Project Management")});

        createJob(recruiter, "Financial & Data Analyst (Contract)", "FinEdge Advisory",
                Sector.PRIVATE, EmploymentType.CONTRACTUAL, WorkMode.HYBRID, "Mumbai",
                6, true, "Analytics Practice", null, null,
                null, null, null, null,
                "B.COM", 0, 3, 540000, 780000, "₹45,000 – ₹65,000 / month", 5,
                LocalDate.now().plusDays(22), "https://careers.example.com/financial-analyst",
                "Support quarterly reporting, variance analysis, and client dashboards during peak audit cycle.",
                "Build SQL reports, reconcile ledgers, present weekly KPI summaries.",
                new Skill[]{s.get("Data Analysis"), s.get("Accounting"), s.get("SQL")},
                new Skill[]{s.get("Communication"), s.get("Python")});

        // 5. Question Bank (36 high-quality MCQs across Govt & Private skills)
        seedQuestions(s);
        log.info("Seeded {} users, {} skills, {} jobs, and {} mock questions.",
                userRepository.count(), skillRepository.count(), jobRepository.count(), questionRepository.count());
    }

    private User createUser(String email, String rawPassword, String fullName, Role role) {
        User u = new User();
        u.setEmail(email);
        u.setFullName(fullName);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setEmailVerified(true);
        u.setEnabled(true);
        u = userRepository.save(u);

        AlertPreference prefs = new AlertPreference();
        prefs.setUser(u);
        prefs.setEnabled(role == Role.JOB_SEEKER);
        prefs.setFrequency(role == Role.JOB_SEEKER ? AlertFrequency.INSTANT : AlertFrequency.OFF);
        prefs.setMinMatchScore(60);
        prefs.setUnsubscribeToken(TokenUtil.hmacSha256(appProperties.hmacSecret(), "unsub:" + u.getId() + ":" + u.getEmail()));
        alertPreferenceRepository.save(prefs);
        return u;
    }

    private Skill addSkill(String name, SkillCategory category, String desc) {
        return skillRepository.save(new Skill(name, category, desc));
    }

    private void createJob(
            User poster, String title, String org, Sector sector, EmploymentType type, WorkMode mode, String location,
            Integer contractMonths, boolean renewable, String dept, String notifNo, String examName,
            Integer ageMin, Integer ageMax, String appFee, String reservation,
            String qualMin, double expMin, Integer expMax, Integer salMin, Integer salMax, String salDisplay,
            int vacancies, LocalDate deadline, String applyUrl, String description, String responsibilities,
            Skill[] required, Skill[] preferred
    ) {
        JobPosting j = new JobPosting();
        j.setPostedBy(poster);
        j.setTitle(title);
        j.setOrganization(org);
        j.setSector(sector);
        j.setEmploymentType(type);
        j.setWorkMode(mode);
        j.setLocation(location);
        j.setContractDurationMonths(contractMonths);
        j.setRenewable(renewable);
        j.setDepartment(dept);
        j.setNotificationNumber(notifNo);
        j.setExamName(examName);
        j.setAgeLimitMin(ageMin);
        j.setAgeLimitMax(ageMax);
        j.setApplicationFee(appFee);
        j.setReservationNotes(reservation);
        j.setQualificationMin(qualMin);
        j.setExperienceMin(BigDecimal.valueOf(expMin));
        j.setExperienceMax(expMax != null ? BigDecimal.valueOf(expMax) : null);
        j.setSalaryMin(salMin);
        j.setSalaryMax(salMax);
        j.setSalaryDisplay(salDisplay);
        j.setVacancies(vacancies);
        j.setDeadline(deadline);
        j.setApplyUrl(applyUrl);
        j.setDescription(description);
        j.setResponsibilities(responsibilities);
        j.setStatus(JobStatus.PUBLISHED);
        j.setPublishedAt(Instant.now());
        j = jobRepository.save(j);

        for (Skill sk : required) {
            jobSkillRepository.save(new JobSkill(j, sk, true, 15));
        }
        for (Skill sk : preferred) {
            jobSkillRepository.save(new JobSkill(j, sk, false, 8));
        }
    }

    private void seedQuestions(Map<String, Skill> s) {
        // Java
        addQ(s.get("Java"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which keyword ensures a variable's value is always read from main memory across threads in Java?",
                "static", "volatile", "final", "transient", "B",
                "volatile guarantees visibility of changes to variables across threads without full mutual exclusion.");
        addQ(s.get("Java"), SectorScope.BOTH, Difficulty.MID,
                "What is the time complexity of looking up a key in a well-distributed Java HashMap?",
                "O(n)", "O(log n)", "O(1) average", "O(n log n)", "C",
                "HashMap uses hashing to achieve O(1) average-time complexity for get and put.");
        addQ(s.get("Java"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which collection preserves insertion order AND disallows duplicate elements?",
                "HashSet", "TreeSet", "LinkedHashSet", "PriorityQueue", "C",
                "LinkedHashSet maintains a doubly-linked list across entries to preserve insertion order.");
        addQ(s.get("Java"), SectorScope.BOTH, Difficulty.MID,
                "Which Java feature introduced lightweight threads managed by the JVM rather than OS threads?",
                "ForkJoinPool", "Virtual Threads", "Daemon Threads", "Callable", "B",
                "Virtual Threads scale I/O-bound concurrency to millions of lightweight threads.");

        // Spring Boot
        addQ(s.get("Spring Boot"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which annotation marks a class as a REST controller returning JSON/data directly?",
                "@Controller", "@RestController", "@Component", "@Repository", "B",
                "@RestController combines @Controller and @ResponseBody.");
        addQ(s.get("Spring Boot"), SectorScope.BOTH, Difficulty.MID,
                "In Spring Security, which PasswordEncoder is recommended for storing user passwords safely?",
                "NoOpPasswordEncoder", "MessageDigestPasswordEncoder (MD5)", "BCryptPasswordEncoder", "PlainTextEncoder", "C",
                "BCrypt applies a salted, adaptive slow hash designed specifically for passwords.");
        addQ(s.get("Spring Boot"), SectorScope.BOTH, Difficulty.MID,
                "What is the main benefit of Flyway in a Spring Boot project?",
                "Auto-generating UI templates", "Version-controlled, repeatable database migrations", "Caching HTTP responses", "Sending SMTP emails", "B",
                "Flyway tracks applied SQL migrations in flyway_schema_history for consistent environments.");
        addQ(s.get("Spring Boot"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which HTTP status code indicates a resource was successfully created?",
                "200 OK", "201 Created", "204 No Content", "302 Found", "B",
                "201 Created is standard for successful POST resource creation.");

        // SQL
        addQ(s.get("SQL"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which SQL clause filters aggregated groups produced by GROUP BY?",
                "WHERE", "HAVING", "ORDER BY", "DISTINCT", "B",
                "WHERE filters individual rows before grouping; HAVING filters groups after aggregation.");
        addQ(s.get("SQL"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which JOIN returns all rows from the left table and matching rows from the right table?",
                "INNER JOIN", "LEFT OUTER JOIN", "RIGHT OUTER JOIN", "CROSS JOIN", "B",
                "LEFT JOIN preserves every row from the left table with NULLs where no right match exists.");
        addQ(s.get("SQL"), SectorScope.BOTH, Difficulty.MID,
                "Why are indexes commonly added to foreign key columns in PostgreSQL?",
                "To prevent NULL values", "To speed up joins and cascading deletes", "To encrypt column data", "To increase row size", "B",
                "Postgres does not auto-index foreign keys; indexing them avoids full sequential scans during joins/deletes.");
        addQ(s.get("SQL"), SectorScope.BOTH, Difficulty.MID,
                "Which constraint guarantees a user cannot receive duplicate alerts for the same job?",
                "NOT NULL", "CHECK", "UNIQUE composite constraint", "DEFAULT", "C",
                "A composite UNIQUE(user_id, job_id, digest_type) prevents duplicates at the database level.");

        // Quantitative Aptitude
        addQ(s.get("Quantitative Aptitude"), SectorScope.BOTH, Difficulty.ENTRY,
                "If a salary increases from ₹40,000 to ₹50,000, what is the percentage increase?",
                "20%", "25%", "10%", "15%", "B",
                "((50000 - 40000) / 40000) × 100 = 25%.");
        addQ(s.get("Quantitative Aptitude"), SectorScope.BOTH, Difficulty.ENTRY,
                "A train travels 180 km in 3 hours. What is its average speed in m/s?",
                "16.67 m/s", "60 m/s", "15 m/s", "18 m/s", "A",
                "60 km/h × (5/18) = 16.67 m/s.");
        addQ(s.get("Quantitative Aptitude"), SectorScope.BOTH, Difficulty.ENTRY,
                "What is the simple interest on ₹10,000 at 8% per annum for 2 years?",
                "₹800", "₹1,600", "₹1,664", "₹2,000", "B",
                "SI = (P × R × T) / 100 = (10000 × 8 × 2) / 100 = ₹1,600.");
        addQ(s.get("Quantitative Aptitude"), SectorScope.BOTH, Difficulty.MID,
                "If A completes a task in 10 days and B in 15 days, how many days will they take together?",
                "5 days", "6 days", "7.5 days", "12 days", "B",
                "Combined rate = 1/10 + 1/15 = 5/30 = 1/6 per day → 6 days.");

        // Logical Reasoning
        addQ(s.get("Logical Reasoning"), SectorScope.BOTH, Difficulty.ENTRY,
                "Find the next number in the series: 2, 6, 12, 20, 30, ?",
                "36", "40", "42", "44", "C",
                "Differences are +4, +6, +8, +10, so next is +12 → 42.");
        addQ(s.get("Logical Reasoning"), SectorScope.BOTH, Difficulty.ENTRY,
                "If ALL clerks are graduates, and SOME graduates are engineers, which conclusion MUST be true?",
                "All clerks are engineers", "Some engineers are graduates", "No clerk is an engineer", "All graduates are clerks", "B",
                "The converse of 'Some A are B' is 'Some B are A'.");
        addQ(s.get("Logical Reasoning"), SectorScope.BOTH, Difficulty.ENTRY,
                "Facing North, you turn 90° clockwise, then 180° anticlockwise. Which direction are you facing?",
                "East", "West", "South", "North", "B",
                "North → East (+90°) → West (-180°).");

        // General Knowledge & Indian Polity
        addQ(s.get("General Knowledge"), SectorScope.GOVERNMENT, Difficulty.ENTRY,
                "Which institution conducts the Combined Graduate Level (CGL) exam for Central Govt posts?",
                "UPSC", "SSC", "NTA", "IBPS", "B",
                "Staff Selection Commission (SSC) conducts CGL examinations.");
        addQ(s.get("General Knowledge"), SectorScope.GOVERNMENT, Difficulty.ENTRY,
                "What does 'NIC' stand for in the context of Indian e-governance?",
                "National Information Council", "National Informatics Centre", "National Internet Commission", "National Innovation Cell", "B",
                "NIC operates under MeitY as India's premier ICT organization.");
        addQ(s.get("Indian Polity"), SectorScope.GOVERNMENT, Difficulty.ENTRY,
                "Which Article of the Indian Constitution guarantees Equality before Law?",
                "Article 14", "Article 19", "Article 21", "Article 32", "A",
                "Article 14 guarantees equality before the law and equal protection of the laws.");
        addQ(s.get("Indian Polity"), SectorScope.GOVERNMENT, Difficulty.ENTRY,
                "Who is the constitutional head of the Union Executive in India?",
                "Prime Minister", "Chief Justice of India", "President of India", "Speaker of Lok Sabha", "C",
                "Under Article 53, the executive power of the Union is vested in the President.");
        addQ(s.get("Indian Polity"), SectorScope.GOVERNMENT, Difficulty.MID,
                "Which Constitutional Amendment introduced the Goods and Services Tax (GST)?",
                "99th", "100th", "101st", "102nd", "C",
                "The 101st Constitutional Amendment Act, 2016 introduced GST.");

        // Cloud & Docker / JS / Python
        addQ(s.get("Cloud & Docker"), SectorScope.BOTH, Difficulty.ENTRY,
                "Why are containers in serverless platforms required to be stateless?",
                "Containers cannot run Java", "Instances scale to zero and requests may hit different instances", "HTTP does not support cookies", "Databases forbid connections", "B",
                "In-memory state is lost when containers scale down or restart.");
        addQ(s.get("Cloud & Docker"), SectorScope.BOTH, Difficulty.MID,
                "What is the primary advantage of a multi-stage Dockerfile build?",
                "Allows multiple databases", "Produces smaller, more secure runtime images without build tools", "Skips compilation", "Disables TLS", "B",
                "Multi-stage builds copy only the compiled JAR into a slim JRE image.");
        addQ(s.get("JavaScript"), SectorScope.PRIVATE, Difficulty.ENTRY,
                "Which method creates a new array containing elements that pass a test function?",
                "map()", "filter()", "reduce()", "forEach()", "B",
                "filter() returns a new array of matching elements without mutating the original.");
        addQ(s.get("Python"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which Python data structure stores unique, unordered elements?",
                "list", "tuple", "set", "dict", "C",
                "A set enforces uniqueness and provides O(1) average membership checks.");

        // Communication / PM / Data / Finance / Core Eng
        addQ(s.get("Communication"), SectorScope.BOTH, Difficulty.ENTRY,
                "When emailing a hiring manager about a job application, what makes a subject line effective?",
                "Leaving it blank", "Urgent!! Open now", "Role Title – Your Name – Key Qualification", "Hi", "C",
                "Clear, specific subject lines help recruiters triage applications quickly.");
        addQ(s.get("Project Management"), SectorScope.BOTH, Difficulty.ENTRY,
                "In Agile Scrum, what is the primary purpose of a Sprint Retrospective?",
                "Demo features to clients", "Reflect on team process and identify improvements", "Approve annual budgets", "Assign salaries", "B",
                "Retrospectives focus on continuous improvement of team workflows.");
        addQ(s.get("Data Analysis"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which metric is less distorted by extreme outliers in salary data?",
                "Mean", "Median", "Range", "Sum", "B",
                "Median represents the middle value and is robust against extreme outliers.");
        addQ(s.get("Accounting"), SectorScope.BOTH, Difficulty.ENTRY,
                "Which accounting equation always holds true for a balance sheet?",
                "Assets = Liabilities + Equity", "Revenue = Assets - Equity", "Assets = Profit + Cash", "Liabilities = Assets + Equity", "A",
                "The fundamental accounting equation balances assets against liabilities and owner equity.");
        addQ(s.get("Civil Engineering"), SectorScope.GOVERNMENT, Difficulty.ENTRY,
                "In civil construction, what does BOQ stand for?",
                "Bill of Quantities", "Base of Quality", "Building Order Quote", "Beam Overload Quotient", "A",
                "A Bill of Quantities itemizes materials, parts, and labor in construction tenders.");
        addQ(s.get("Civil Engineering"), SectorScope.GOVERNMENT, Difficulty.ENTRY,
                "What is the standard curing period typically recommended for Ordinary Portland Cement concrete?",
                "1 day", "3 days", "7 to 28 days (28 days for full strength)", "90 days", "C",
                "Concrete is evaluated for characteristic compressive strength at 28 days.");
        addQ(s.get("Electrical Engineering"), SectorScope.GOVERNMENT, Difficulty.ENTRY,
                "According to Ohm's Law, voltage (V) equals:",
                "I / R", "I × R", "R / I", "I² × R", "B",
                "Ohm's Law states V = I × R.");
    }

    private void addQ(Skill skill, SectorScope scope, Difficulty diff, String text,
                      String a, String b, String c, String d, String correct, String explanation) {
        QuestionBank q = new QuestionBank();
        q.setSkill(skill);
        q.setSectorScope(scope);
        q.setDifficulty(diff);
        q.setQuestionText(text);
        q.setOptionA(a);
        q.setOptionB(b);
        q.setOptionC(c);
        q.setOptionD(d);
        q.setCorrectOption(correct);
        q.setExplanation(explanation);
        q.setActive(true);
        questionRepository.save(q);
    }
}
