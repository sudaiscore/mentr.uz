package uz.mentr.api.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import uz.mentr.api.group.Group;
import uz.mentr.api.group.GroupRepository;
import uz.mentr.api.group.GroupStatus;
import uz.mentr.api.group.GroupStudent;
import uz.mentr.api.group.GroupStudentRepository;
import uz.mentr.api.group.GroupStudentStatus;
import uz.mentr.api.group.PaymentDueType;
import uz.mentr.api.notification.Notification;
import uz.mentr.api.notification.NotificationChannel;
import uz.mentr.api.notification.NotificationEventType;
import uz.mentr.api.notification.NotificationRepository;
import uz.mentr.api.parentlink.StudentParent;
import uz.mentr.api.parentlink.StudentParentRepository;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.student.StudentStatus;
import uz.mentr.api.user.User;
import uz.mentr.api.user.UserRepository;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.ParentProfileRepository;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;
import uz.mentr.api.user.profile.TeacherProfileRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractApiIntegrationTest {

    private static final AtomicInteger PHONE_COUNTER = new AtomicInteger(100_000_000);

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected TeacherProfileRepository teacherProfileRepository;

    @Autowired
    protected ParentProfileRepository parentProfileRepository;

    @Autowired
    protected StudentRepository studentRepository;

    @Autowired
    protected StudentParentRepository studentParentRepository;

    @Autowired
    protected GroupRepository groupRepository;

    @Autowired
    protected GroupStudentRepository groupStudentRepository;

    @Autowired
    protected NotificationRepository notificationRepository;

    @BeforeEach
    void clearJwtSessionSideEffects() {
        // Unique phones are used per test, so no cleanup is required here.
    }

    protected String uniquePhone() {
        return "+998" + PHONE_COUNTER.incrementAndGet();
    }

    protected User createUser(String phone, String rawPassword, UserRole role, boolean active) {
        User user = new User();
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setActive(active);
        return userRepository.save(user);
    }

    protected TeacherProfile createTeacher(String fullName, String phone, String rawPassword) {
        User user = createUser(phone, rawPassword, UserRole.TEACHER, true);
        TeacherProfile teacher = new TeacherProfile();
        teacher.setUser(user);
        teacher.setFullName(fullName);
        teacher = teacherProfileRepository.save(teacher);
        user.setTeacherProfile(teacher);
        userRepository.save(user);
        return teacher;
    }

    protected ParentProfile createParent(String fullName, String phone, String rawPassword) {
        User user = createUser(phone, rawPassword, UserRole.PARENT, true);
        ParentProfile parent = new ParentProfile();
        parent.setUser(user);
        parent.setFullName(fullName);
        parent = parentProfileRepository.save(parent);
        user.setParentProfile(parent);
        userRepository.save(user);
        return parent;
    }

    protected StudentProfile createStudent(
            TeacherProfile teacher,
            String firstName,
            String lastName,
            String phone,
            String rawPassword
    ) {
        User user = createUser(phone, rawPassword, UserRole.STUDENT, true);
        StudentProfile student = new StudentProfile();
        student.setTeacher(teacher);
        student.setUser(user);
        student.setFirstName(firstName);
        student.setLastName(lastName);
        student.setPhone(phone);
        student.setStatus(StudentStatus.ACTIVE);
        student = studentRepository.save(student);
        user.setStudentProfile(student);
        userRepository.save(user);
        return student;
    }

    protected StudentProfile createTeacherOwnedStudentWithoutAccount(
            TeacherProfile teacher,
            String firstName,
            String lastName
    ) {
        StudentProfile student = new StudentProfile();
        student.setTeacher(teacher);
        student.setFirstName(firstName);
        student.setLastName(lastName);
        student.setStatus(StudentStatus.ACTIVE);
        return studentRepository.save(student);
    }

    protected void linkParentToStudent(ParentProfile parent, StudentProfile student) {
        StudentParent link = new StudentParent();
        link.setParent(parent);
        link.setStudent(student);
        studentParentRepository.save(link);
    }

    protected Group createGroup(TeacherProfile teacher, String name, BigDecimal monthlyFee) {
        Group group = new Group();
        group.setTeacher(teacher);
        group.setName(name);
        group.setMonthlyFee(monthlyFee);
        group.setPaymentDueType(PaymentDueType.BEGINNING_OF_MONTH);
        group.setLessonDurationMinutes(90);
        group.setStatus(GroupStatus.ACTIVE);
        return groupRepository.save(group);
    }

    protected GroupStudent addActiveMembership(Group group, TeacherProfile teacher, StudentProfile student) {
        GroupStudent membership = new GroupStudent();
        membership.setGroup(group);
        membership.setTeacher(teacher);
        membership.setStudent(student);
        membership.setStatus(GroupStudentStatus.ACTIVE);
        return groupStudentRepository.save(membership);
    }

    protected Notification createNotification(User owner, TeacherProfile teacher, NotificationEventType eventType, String title) {
        Notification notification = new Notification();
        notification.setUser(owner);
        notification.setTeacher(teacher);
        notification.setEventType(eventType);
        notification.setTitle(title);
        notification.setBody("Body for " + title);
        notification.setChannel(NotificationChannel.in_app);
        notification.setSentAt(Instant.now());
        notification.setRead(false);
        return notificationRepository.save(notification);
    }

    protected String loginAndGetAccessToken(String phone, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginPayload(phone, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }

    protected String bearer(String token) {
        return "Bearer " + token;
    }

    protected JsonNode readBody(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    protected record FamilyBundle(
            TeacherProfile teacher,
            ParentProfile parent,
            StudentProfile student,
            Group group
    ) {
    }

    protected FamilyBundle createLinkedFamily(String suffix) {
        String teacherPhone = uniquePhone();
        String parentPhone = uniquePhone();
        String studentPhone = uniquePhone();

        TeacherProfile teacher = createTeacher("Teacher " + suffix, teacherPhone, "changeme1");
        ParentProfile parent = createParent("Parent " + suffix, parentPhone, "changeme1");
        StudentProfile student = createStudent(teacher, "Student", suffix, studentPhone, "changeme1");
        linkParentToStudent(parent, student);
        Group group = createGroup(teacher, "Group " + suffix, BigDecimal.valueOf(450_000));
        addActiveMembership(group, teacher, student);
        return new FamilyBundle(teacher, parent, student, group);
    }

    private record LoginPayload(String phone, String password) {
    }
}
