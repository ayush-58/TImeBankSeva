package com.timebankseva.config;

import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.HelpRequest;
import com.timebankseva.model.MemberFactory;
import com.timebankseva.model.Role;
import com.timebankseva.repository.HelpRequestRepository;
import com.timebankseva.repository.RatingRepository;
import com.timebankseva.repository.SkillRepository;
import com.timebankseva.repository.UserRepository;
import com.timebankseva.service.WalletService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;

/**
 * Verifies MySQL connectivity on startup, initializes schema safely,
 * and seeds demonstration data only if the database is empty.
 */
@Component
public class DatabaseInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final HelpRequestRepository requestRepository;
    private final RatingRepository ratingRepository;
    private final WalletService walletService;
    private final BCryptPasswordEncoder passwordEncoder;

    public DatabaseInitializer(DataSource dataSource,
                               JdbcTemplate jdbc,
                               UserRepository userRepository,
                               SkillRepository skillRepository,
                               HelpRequestRepository requestRepository,
                               RatingRepository ratingRepository,
                               WalletService walletService,
                               BCryptPasswordEncoder passwordEncoder) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.requestRepository = requestRepository;
        this.ratingRepository = ratingRepository;
        this.walletService = walletService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        try (Connection conn = dataSource.getConnection()) {
            log.info("Connected to MySQL database: {}", conn.getMetaData().getURL());
        } catch (Exception ex) {
            String msg = """
                ======================================================================
                TIMEBANK SEVA - DATABASE CONNECTION ERROR
                Could not connect to MySQL 8 (timebank_db).
                Please verify:
                  1. MySQL Server 8 is running on localhost:3306
                  2. Database 'timebank_db' exists (run database/create-database.sql)
                  3. DB_USERNAME and DB_PASSWORD environment variables are set
                Underlying error: %s
                ======================================================================
                """.formatted(ex.getMessage());
            log.error(msg);
            throw new IllegalStateException("MySQL database unavailable: " + ex.getMessage(), ex);
        }

        // Safely create tables if they do not exist (never drops existing data)
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("schema.sql"));
        populator.execute(dataSource);
        log.info("Database schema verified.");

        seedDemoDataIfEmpty();
    }

    private void seedDemoDataIfEmpty() {
        if (userRepository.countAll() > 0) {
            log.info("Existing member records detected; skipping demo data seeding.");
            return;
        }

        log.info("Seeding initial TimeBank Seva demonstration data (demo password: Seva@2026)...");
        String demoHash = passwordEncoder.encode("Seva@2026");

        Long meeraId = createDemoUser("Meera Deshmukh", "meera.senior@timebank.local", demoHash, Role.SENIOR,
                "Indiranagar", "Retired school principal who loves Marathi literature, classical music, and traditional recipes.", true, "9845011111");
        Long raghavanId = createDemoUser("Raghavan Nair", "raghavan.senior@timebank.local", demoHash, Role.SENIOR,
                "Koramangala", "Former civil engineer learning smartphone banking and eager to mentor students in Malayalam and math.", true, "9845022222");
        Long aaravId = createDemoUser("Aarav Kulkarni", "aarav.student@timebank.local", demoHash, Role.STUDENT,
                "Indiranagar", "B.Tech Computer Science undergraduate passionate about digital literacy and community service.", true, "9845033333");
        Long diyaId = createDemoUser("Diya Menon", "diya.student@timebank.local", demoHash, Role.STUDENT,
                "Koramangala", "Second-year undergraduate helping elders with video calls, UPI safety, and errands.", false, "9845044444");
        Long coordId = createDemoUser("Ananya Sharma", "coordinator@timebank.local", demoHash, Role.COORDINATOR,
                "Indiranagar", "TimeBank Seva neighbourhood coordinator overseeing trust, verification, and community credits.", true, "9845055555");

        // Welcome wallets + seed credits
        for (Long uid : new Long[]{meeraId, raghavanId, aaravId, diyaId, coordId}) {
            walletService.initializeWelcomeWallet(uid);
        }
        walletService.creditAccount(meeraId, null, "EARN", new BigDecimal("5.00"), "Initial community seed credits");
        walletService.creditAccount(raghavanId, null, "EARN", new BigDecimal("3.00"), "Initial community seed credits");
        walletService.creditAccount(aaravId, null, "EARN", new BigDecimal("2.50"), "Earned from helping seniors in Indiranagar");
        walletService.creditAccount(coordId, new BigDecimal("23.00"), "Community Time Pool reserve allocation");

        // Skills
        Long s1 = skillRepository.insertSkillIfAbsent("Smartphone & WhatsApp Basics", "DIGITAL_HELP");
        Long s2 = skillRepository.insertSkillIfAbsent("UPI & Safe Digital Payments", "DIGITAL_HELP");
        Long s3 = skillRepository.insertSkillIfAbsent("Regional Language Mentoring", "TUTORING");
        Long s4 = skillRepository.insertSkillIfAbsent("Home-style Cooking & Recipes", "TUTORING");
        Long s5 = skillRepository.insertSkillIfAbsent("Pharmacy & Grocery Errands", "ERRANDS");
        Long s6 = skillRepository.insertSkillIfAbsent("Morning Walk & Reading Companion", "COMPANIONSHIP");

        skillRepository.addMemberSkill(meeraId, s3, "EXPERT");
        skillRepository.addMemberSkill(meeraId, s4, "EXPERT");
        skillRepository.addMemberSkill(raghavanId, s3, "EXPERT");
        skillRepository.addMemberSkill(aaravId, s1, "EXPERT");
        skillRepository.addMemberSkill(aaravId, s2, "EXPERT");
        skillRepository.addMemberSkill(aaravId, s5, "INTERMEDIATE");
        skillRepository.addMemberSkill(diyaId, s1, "INTERMEDIATE");
        skillRepository.addMemberSkill(diyaId, s6, "INTERMEDIATE");

        // Sample Help Requests
        Long r1 = insertRequest(meeraId, "Setting up UPI & checking bank passbook app",
                "Need patient guidance to check transactions safely and spot scam messages.",
                "DIGITAL_HELP", "Indiranagar", LocalDate.now().plusDays(2), new BigDecimal("1.00"));
        walletService.holdCredits(meeraId, r1, new BigDecimal("1.00"), "Setting up UPI & checking bank passbook app");

        Long r2 = insertRequest(raghavanId, "Organise family photo album onto Google Drive",
                "Want to back up 200 old family photos and share them with grandchildren.",
                "DIGITAL_HELP", "Koramangala", LocalDate.now().plusDays(3), new BigDecimal("1.50"));
        walletService.holdCredits(raghavanId, r2, new BigDecimal("1.50"), "Organise family photo album onto Google Drive");
        requestRepository.acceptRequest(r2, aaravId);

        Long r3 = insertRequest(aaravId, "Conversational Marathi & traditional Puran Poli recipe",
                "Would love to learn everyday Marathi phrases and authentic festival cooking.",
                "TUTORING", "Indiranagar", LocalDate.now().minusDays(3), new BigDecimal("2.00"));
        requestRepository.acceptRequest(r3, meeraId);
        requestRepository.markRequesterConfirmed(r3);
        requestRepository.markVolunteerConfirmed(r3);
        requestRepository.updateStatus(r3, "COMPLETED");
        ratingRepository.insertOrUpdate(r3, aaravId, meeraId, 5,
                "Meera ji was so warm and patient—best Marathi lesson and Puran Poli tips ever!");

        Long r4 = insertRequest(meeraId, "Evening pharmacy & fresh produce pickup",
                "Looking for a verified volunteer near 12th Main to pick up monthly medicines.",
                "ERRANDS", "Indiranagar", LocalDate.now().plusDays(4), new BigDecimal("1.00"));
        walletService.holdCredits(meeraId, r4, new BigDecimal("1.00"), "Evening pharmacy & fresh produce pickup");

        Long r5 = insertRequest(raghavanId, "Sunday afternoon park walk & newspaper reading",
                "Enjoyable 1-hour stroll and discussion of current affairs.",
                "COMPANIONSHIP", "Koramangala", LocalDate.now().plusDays(5), new BigDecimal("1.00"));
        walletService.holdCredits(raghavanId, r5, new BigDecimal("1.00"), "Sunday afternoon park walk & newspaper reading");

        log.info("Demonstration data seeded successfully.");
    }

    private Long createDemoUser(String name, String email, String hash, Role role, String area, String bio, boolean verified, String phone) {
        CommunityMember m = MemberFactory.create(role);
        m.setFullName(name);
        m.setEmail(email);
        m.setPasswordHash(hash);
        m.setArea(area);
        m.setBio(bio);
        m.setVerified(verified);
        m.setPhone(phone);
        return userRepository.insert(m);
    }

    private Long insertRequest(Long requesterId, String title, String desc, String cat, String area, LocalDate date, BigDecimal hours) {
        HelpRequest hr = new HelpRequest();
        hr.setRequesterId(requesterId);
        hr.setTitle(title);
        hr.setDescription(desc);
        hr.setCategory(cat);
        hr.setArea(area);
        hr.setScheduledDate(date);
        hr.setDurationHours(hours);
        return requestRepository.insert(hr);
    }
}
