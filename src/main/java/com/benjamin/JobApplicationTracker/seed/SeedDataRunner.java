package com.benjamin.JobApplicationTracker.seed;

import com.benjamin.JobApplicationTracker.entity.Application;
import com.benjamin.JobApplicationTracker.entity.ApplicationState;
import com.benjamin.JobApplicationTracker.entity.Company;
import com.benjamin.JobApplicationTracker.entity.Contact;
import com.benjamin.JobApplicationTracker.entity.Position;
import com.benjamin.JobApplicationTracker.entity.Role;
import com.benjamin.JobApplicationTracker.entity.User;
import com.benjamin.JobApplicationTracker.entity.UserStatus;
import com.benjamin.JobApplicationTracker.repository.ApplicationRepository;
import com.benjamin.JobApplicationTracker.repository.CompanyRepository;
import com.benjamin.JobApplicationTracker.repository.ContactRepository;
import com.benjamin.JobApplicationTracker.repository.PositionRepository;
import com.benjamin.JobApplicationTracker.repository.UserRepository;
import com.benjamin.JobApplicationTracker.util.EmailNormalizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@Profile("dev")
public class SeedDataRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final PositionRepository positionRepository;
    private final ContactRepository contactRepository;
    private final ApplicationRepository applicationRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${seed.admin.email}")
    private String adminEmail;

    @Value("${seed.admin.password}")
    private String adminPassword;

    @Value("${seed.user.email}")
    private String userEmailPrefix;

    @Value("${seed.user.password}")
    private String userPassword;

    public SeedDataRunner(UserRepository userRepository, CompanyRepository companyRepository,
                          PositionRepository positionRepository, ContactRepository contactRepository,
                          ApplicationRepository applicationRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.positionRepository = positionRepository;
        this.contactRepository = contactRepository;
        this.applicationRepository = applicationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }

        createUser(adminEmail, adminPassword, "Admin", Role.ADMIN, UserStatus.APPROVED);

        User[] users = new User[4];
        for (int i = 1; i <= users.length; i++) {
            users[i - 1] = createUser(
                    userEmailPrefix + i + "@example.com",
                    userPassword,
                    "User " + i,
                    Role.SIMPLE_USER,
                    i <= 2 ? UserStatus.APPROVED : (i == 3 ? UserStatus.PENDING : UserStatus.BANNED)
            );
        }

        Company acme = createCompany("Acme", "https://acme.example.com", users[0]);
        Company globex = createCompany("Globex", "https://globex.example.com", users[0]);
        Company initech = createCompany("Initech", "https://initech.example.com", users[1]);

        createPosition("Backend Developer", "API work", "Paris", "LinkedIn", acme);
        Position frontend = createPosition("Frontend Developer", "UI work", "Remote", "Company website", acme);
        Position devops = createPosition("DevOps Engineer", "Infrastructure work", "Lyon", "LinkedIn", acme);
        createPosition("Data Analyst", "Reporting work", "Remote", "Job board", globex);
        createPosition("Support Engineer", "Customer support", "Bordeaux", null, initech);

        createApplication(frontend, ApplicationState.TO_SEND, "Email", null);
        createApplication(devops, ApplicationState.SENT, "Careers page", LocalDate.now().minusDays(3));

        createContact("Jean Recruteur", "Recruiter", "0102030405", "jean@example.com", "Paris", acme);
        createContact("Marie Manager", "Hiring Manager", "0601020304", "marie@example.com", "Lyon", acme);
        createContact("Paul RH", "HR", "0506070809", "paul@example.com", "Bordeaux", initech);
    }

    private User createUser(String email, String rawPassword, String name, Role role, UserStatus status) {
        User user = new User();
        user.setName(name);
        user.setEmail(EmailNormalizer.normalize(email));
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setUserStatus(status);
        return userRepository.save(user);
    }

    private Company createCompany(String name, String website, User owner) {
        Company company = new Company();
        company.setName(name);
        company.setWebsite(website);
        company.setUser(owner);
        return companyRepository.save(company);
    }

    private Position createPosition(String title, String description, String location,
                                    String publicationChannel, Company company) {
        Position position = new Position();
        position.setTitle(title);
        position.setDescription(description);
        position.setLocation(location);
        position.setPublicationChannel(publicationChannel);
        position.setCompany(company);
        return positionRepository.save(position);
    }

    private void createApplication(Position position, ApplicationState state,
                                   String applicationChannel, LocalDate date) {
        Application application = new Application();
        application.setState(state);
        application.setApplicationChannel(applicationChannel);
        application.setDate(date);
        application.setPosition(position);
        position.setApplication(application);
        applicationRepository.save(application);
    }

    private void createContact(String name, String role, String phoneNumber, String email,
                               String city, Company company) {
        Contact contact = new Contact();
        contact.setName(name);
        contact.setRole(role);
        contact.setPhoneNumber(phoneNumber);
        contact.setEmail(email);
        contact.setCity(city);
        contact.setCompany(company);
        contactRepository.save(contact);
    }
}
