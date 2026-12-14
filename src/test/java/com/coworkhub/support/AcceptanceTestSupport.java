package com.coworkhub.support;

import com.coworkhub.config.security.AuthenticatedUser;
import com.coworkhub.config.security.JwtService;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Role;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.entity.RoomType;
import com.coworkhub.persistence.entity.UserAccount;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Base comun de pruebas: H2 en modo MySQL, datos deterministas y tokens JWT de cada rol.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AcceptanceTestSupport {

    protected static final BigDecimal ROOM_A_RATE = new BigDecimal("100.00");
    protected static final BigDecimal ROOM_B_RATE = new BigDecimal("50.00");

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JwtService jwtService;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected LocationRepository locationRepository;

    @Autowired
    protected RoomRepository roomRepository;

    @Autowired
    protected EquipmentRepository equipmentRepository;

    @Autowired
    protected AdditionalServiceRepository additionalServiceRepository;

    @Autowired
    protected MembershipPlanRepository membershipPlanRepository;

    @Autowired
    protected MemberRepository memberRepository;

    @Autowired
    protected UserAccountRepository userAccountRepository;

    @Autowired
    protected BookingRepository bookingRepository;

    @Autowired
    protected PlatformTransactionManager transactionManager;

    protected Location location;
    protected Room roomA;
    protected Room roomB;
    protected Room inactiveRoom;
    protected MembershipPlan plan;
    protected AdditionalService catering;
    protected AdditionalService recording;
    protected Member ana;
    protected Member carlos;
    protected Member sofia;
    protected String adminToken;
    protected String receptionToken;
    protected String anaToken;
    protected String carlosToken;

    @BeforeEach
    void seedBaseData() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> initializeData());
    }

    private void initializeData() {
        cleanDatabase();

        location = locationRepository.save(new Location(
                "Sede Test", "Bogota", "Calle Test 123", LocalTime.of(8, 0), LocalTime.of(20, 0)
        ));
        roomA = roomRepository.save(new Room(
                "Sala A", RoomType.MEETING_ROOM, 10, ROOM_A_RATE, true, location
        ));
        roomB = roomRepository.save(new Room(
                "Sala B", RoomType.PRIVATE_OFFICE, 4, ROOM_B_RATE, true, location
        ));
        inactiveRoom = roomRepository.save(new Room(
                "Sala Inactiva", RoomType.DESK, 5, new BigDecimal("30.00"), false, location
        ));

        Equipment projector = equipmentRepository.save(new Equipment("Proyector"));
        roomA.getEquipment().add(projector);
        roomA = roomRepository.save(roomA);

        catering = additionalServiceRepository.save(new AdditionalService("Catering", new BigDecimal("25.00")));
        recording = additionalServiceRepository.save(new AdditionalService("Grabacion", new BigDecimal("30.00")));

        plan = membershipPlanRepository.save(new MembershipPlan("Plan Test", 0, BigDecimal.ZERO, 10));

        UserAccount adminAccount = userAccountRepository.save(new UserAccount(
                "admin", passwordEncoder.encode("admin123"), Role.ADMIN
        ));
        UserAccount receptionAccount = userAccountRepository.save(new UserAccount(
                "recepcion", passwordEncoder.encode("recepcion123"), Role.RECEPTIONIST
        ));
        UserAccount anaAccount = userAccountRepository.save(new UserAccount(
                "ana", passwordEncoder.encode("ana123"), Role.MEMBER
        ));
        UserAccount carlosAccount = userAccountRepository.save(new UserAccount(
                "carlos", passwordEncoder.encode("carlos123"), Role.MEMBER
        ));

        ana = memberRepository.save(new Member(
                "1001", "Ana Gomez", "ana@test.com", MemberStatus.ACTIVE, plan, anaAccount
        ));
        carlos = memberRepository.save(new Member(
                "1002", "Carlos Ruiz", "carlos@test.com", MemberStatus.ACTIVE, plan, carlosAccount
        ));
        sofia = memberRepository.save(new Member(
                "1003", "Sofia Vargas", "sofia@test.com", MemberStatus.SUSPENDED, plan, null
        ));

        adminToken = tokenFor("admin", Role.ADMIN, null);
        receptionToken = tokenFor("recepcion", Role.RECEPTIONIST, null);
        anaToken = tokenFor("ana", Role.MEMBER, ana.getId());
        carlosToken = tokenFor("carlos", Role.MEMBER, carlos.getId());

        // Evita variables sin uso en compiladores estrictos.
        if (adminAccount.getId() == null || receptionAccount.getId() == null) {
            throw new IllegalStateException("Las cuentas base no se persistieron");
        }
    }

    protected String tokenFor(String username, Role role, Long memberId) {
        return jwtService.generateToken(new AuthenticatedUser(1L, username, "irrelevant", role, memberId));
    }

    protected LocalDate tomorrow() {
        return LocalDate.now().plusDays(1);
    }

    protected Booking saveBooking(Room room, Member member, LocalDateTime start, LocalDateTime end, BookingStatus status) {
        Booking booking = new Booking();
        booking.setRoom(room);
        booking.setMember(member);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setAttendees(2);
        booking.setStatus(status);
        booking.setRoomCost(new BigDecimal("100.00"));
        booking.setServicesCost(BigDecimal.ZERO);
        booking.setTotalCost(new BigDecimal("100.00"));
        booking.setCancellationFee(BigDecimal.ZERO);
        return bookingRepository.save(booking);
    }

    private void cleanDatabase() {
        bookingRepository.deleteAll();
        memberRepository.deleteAll();
        userAccountRepository.deleteAll();
        roomRepository.deleteAll();
        equipmentRepository.deleteAll();
        locationRepository.deleteAll();
        membershipPlanRepository.deleteAll();
        additionalServiceRepository.deleteAll();
        bookingRepository.flush();
    }
}
