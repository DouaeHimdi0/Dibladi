package com.dibladi.dibladibackend.service;

import com.dibladi.dibladibackend.entity.Client;
import com.dibladi.dibladibackend.entity.Order;
import com.dibladi.dibladibackend.entity.OrderItem;
import com.dibladi.dibladibackend.entity.PasswordResetRateLimit;
import com.dibladi.dibladibackend.entity.PasswordResetToken;
import com.dibladi.dibladibackend.entity.Product;
import com.dibladi.dibladibackend.entity.ProductVariant;
import com.dibladi.dibladibackend.entity.Review;
import com.dibladi.dibladibackend.entity.User;
import com.dibladi.dibladibackend.entity.Vendor;
import com.dibladi.dibladibackend.enums.AccountStatus;
import com.dibladi.dibladibackend.enums.OrderStatus;
import com.dibladi.dibladibackend.enums.UserRole;
import com.dibladi.dibladibackend.repository.ClientRepository;
import com.dibladi.dibladibackend.repository.OrderItemRepository;
import com.dibladi.dibladibackend.repository.OrderRepository;
import com.dibladi.dibladibackend.repository.PasswordResetRateLimitRepository;
import com.dibladi.dibladibackend.repository.PasswordResetTokenRepository;
import com.dibladi.dibladibackend.repository.ProductRepository;
import com.dibladi.dibladibackend.repository.UserRepository;
import com.dibladi.dibladibackend.repository.VendorRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:password-reset;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class PasswordResetDataIntegrityTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VendorRepository vendorRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @MockBean
    private PasswordResetRateLimitRepository rateLimitRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final PasswordResetTokenService tokenService = new PasswordResetTokenService();
    private RecordingEmailService emailService;
    private PasswordResetService passwordResetService;

    @BeforeEach
    void setUpService() {
        when(rateLimitRepository.findById(anyString())).thenAnswer(invocation -> {
            PasswordResetRateLimit entry = new PasswordResetRateLimit();
            entry.setScopeHash(invocation.getArgument(0));
            entry.setWindowStartedAt(LocalDateTime.now());
            entry.setRequestCount(1);
            return Optional.of(entry);
        });
        emailService = new RecordingEmailService();
        passwordResetService = new PasswordResetService(
                userRepository,
                tokenRepository,
                rateLimitRepository,
                tokenService,
                passwordEncoder,
                emailService);
        ReflectionTestUtils.setField(passwordResetService, "tokenValidityMinutes", 60L);
    }

    @Test
    void resetChangesOnlyPasswordAndTokenUsageForExistingSellerData() {
        User sellerUser = userRepository.saveAndFlush(User.builder()
                .email("seller@example.com")
                .password(passwordEncoder.encode("OldPassword123"))
                .role(UserRole.VENDOR)
                .status(AccountStatus.ACTIVE)
                .build());
        Vendor vendor = vendorRepository.saveAndFlush(Vendor.builder()
                .user(sellerUser)
                .firstName("Samira")
                .lastName("Amrani")
                .phone("0600000000")
                .shopName("Atelier Samira")
                .city("Casablanca")
                .shopAddress("10 rue des artisans")
                .score(4)
                .isApproved(true)
                .build());

        List<Product> products = new ArrayList<>();
        for (int index = 1; index <= 3; index++) {
            products.add(productRepository.saveAndFlush(Product.builder()
                    .name("Produit " + index)
                    .description("Description " + index)
                    .price(new BigDecimal("120.00"))
                    .deliveryFee(new BigDecimal("20.00"))
                    .stockQuantity(5)
                    .images(List.of("https://example.com/product-" + index + ".png"))
                    .vendor(vendor)
                    .isActive(true)
                    .averageRating(0.0)
                    .reviewsCount(0)
                    .build()));
        }

        ProductVariant variant = ProductVariant.builder()
                .product(products.get(0))
                .combinationLabel("Taille: M")
                .price(new BigDecimal("120.00"))
                .stockQuantity(3)
                .isAvailable(true)
                .build();
        entityManager.persist(variant);

        User clientUser = userRepository.saveAndFlush(User.builder()
                .email("client@example.com")
                .password(passwordEncoder.encode("ClientPassword123"))
                .role(UserRole.CLIENT)
                .status(AccountStatus.ACTIVE)
                .build());
        Client client = clientRepository.saveAndFlush(Client.builder()
                .user(clientUser)
                .firstName("Youssef")
                .lastName("Idrissi")
                .phone("0611111111")
                .build());
        Order order = orderRepository.saveAndFlush(Order.builder()
                .orderNumber("RESET-INTEGRITY-001")
                .client(client)
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("120.00"))
                .commission(new BigDecimal("9.60"))
                .commissionRate(new BigDecimal("0.08"))
                .commissionAmount(new BigDecimal("9.60"))
                .vendorAmount(new BigDecimal("110.40"))
                .deliveryFirstName("Youssef")
                .deliveryLastName("Idrissi")
                .deliveryAddress("20 rue du centre")
                .deliveryCity("Rabat")
                .deliveryPostalCode("10000")
                .deliveryPhone("0611111111")
                .build());
        orderItemRepository.saveAndFlush(OrderItem.builder()
                .order(order)
                .product(products.get(0))
                .vendor(vendor)
                .quantity(1)
                .unitPrice(new BigDecimal("120.00"))
                .totalPrice(new BigDecimal("120.00"))
                .build());
        entityManager.persist(Review.builder()
                .product(products.get(0))
                .client(client)
                .rating(5)
                .comment("Très bon produit")
                .build());
        entityManager.flush();
        entityManager.clear();

        List<Map<String, Object>> usersBefore = jdbcTemplate.queryForList("SELECT * FROM users ORDER BY id");
        Map<String, List<Map<String, Object>>> businessTablesBefore = snapshotBusinessTables();
        Long sellerUserId = sellerUser.getId();
        Long vendorId = vendor.getId();
        LocalDateTime requestStartedAt = LocalDateTime.now();

        passwordResetService.requestReset("seller@example.com", "192.0.2.10");

        assertEquals(1, emailService.passwordResetEmails.size());
        assertEquals("seller@example.com", emailService.passwordResetEmails.get(0).to());
        String rawToken = emailService.passwordResetEmails.get(0).token();
        PasswordResetToken issuedToken = tokenRepository.findAll().get(0);
        assertTrue(issuedToken.getExpiresAt().isAfter(requestStartedAt.plusMinutes(59)));
        assertTrue(issuedToken.getExpiresAt().isBefore(requestStartedAt.plusMinutes(61)));
        assertEquals(3, productRepository.count());
        assertEquals(1, vendorRepository.count());
        assertEquals(1, orderRepository.count());

        passwordResetService.resetPassword(rawToken, "NewPassword456");
        entityManager.clear();

        List<Map<String, Object>> usersAfter = jdbcTemplate.queryForList("SELECT * FROM users ORDER BY id");
        assertEquals(usersBefore.size(), usersAfter.size());
        for (int index = 0; index < usersBefore.size(); index++) {
            Map<String, Object> before = usersBefore.get(index);
            Map<String, Object> after = usersAfter.get(index);
            if (numberValue(before, "id").longValue() == sellerUserId) {
                assertNotEquals(value(before, "password"), value(after, "password"));
                for (String column : before.keySet()) {
                    if (!column.equalsIgnoreCase("password")) {
                        assertEquals(value(before, column), value(after, column), column);
                    }
                }
            } else {
                assertEquals(before, after);
            }
        }
        assertEquals(sellerUserId, userRepository.findByEmail("seller@example.com").orElseThrow().getId());
        assertEquals(vendorId, vendorRepository.findByUserId(sellerUserId).orElseThrow().getId());
        assertTrue(passwordEncoder.matches("NewPassword456",
                userRepository.findById(sellerUserId).orElseThrow().getPassword()));
        assertEquals(businessTablesBefore, snapshotBusinessTables());

        PasswordResetToken usedToken = tokenRepository.findAll().get(0);
        assertNotNull(usedToken.getUsedAt());
        assertThrows(IllegalArgumentException.class,
                () -> passwordResetService.resetPassword(rawToken, "AnotherPassword789"));
    }

    @Test
    void onlyActiveLocalPasswordAccountsReceiveResetLinksAndGoogleAccountsGetReminder() {
        User client = saveUser("active-client@example.com", UserRole.CLIENT, AccountStatus.ACTIVE, "ClientPass123");
        User admin = saveUser("active-admin@example.com", UserRole.ADMIN, AccountStatus.ACTIVE, "AdminPass123");
        User suspended = saveUser("suspended@example.com", UserRole.VENDOR, AccountStatus.SUSPENDED, "VendorPass123");
        User deleted = saveUser("deleted@example.com", UserRole.CLIENT, AccountStatus.DELETED, "DeletedPass123");
        User google = saveUser("google@example.com", UserRole.CLIENT, AccountStatus.ACTIVE, null);

        passwordResetService.requestReset(client.getEmail(), "192.0.2.11");
        passwordResetService.requestReset(admin.getEmail(), "192.0.2.12");
        passwordResetService.requestReset(suspended.getEmail(), "192.0.2.13");
        passwordResetService.requestReset(deleted.getEmail(), "192.0.2.14");
        passwordResetService.requestReset(google.getEmail(), "192.0.2.15");

        assertEquals(List.of(client.getEmail(), admin.getEmail()),
                emailService.passwordResetEmails.stream().map(PasswordResetEmail::to).toList());
        assertEquals(List.of(google.getEmail()), emailService.googleSignInReminders);
        assertEquals(2, tokenRepository.count());
        assertEquals(0, tokenRepository.countByUserId(suspended.getId()));
        assertEquals(0, tokenRepository.countByUserId(deleted.getId()));
        assertEquals(0, tokenRepository.countByUserId(google.getId()));
        assertEquals(AccountStatus.SUSPENDED,
                userRepository.findById(suspended.getId()).orElseThrow().getStatus());
        assertEquals(AccountStatus.DELETED,
                userRepository.findById(deleted.getId()).orElseThrow().getStatus());
        assertNull(userRepository.findById(google.getId()).orElseThrow().getPassword());

        String suspendedToken = "suspended-reset-token";
        String deletedToken = "deleted-reset-token";
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(60);
        tokenRepository.saveAndFlush(PasswordResetToken.builder()
                .user(suspended)
                .tokenHash(tokenService.hashToken(suspendedToken))
                .expiresAt(expiresAt)
                .build());
        tokenRepository.saveAndFlush(PasswordResetToken.builder()
                .user(deleted)
                .tokenHash(tokenService.hashToken(deletedToken))
                .expiresAt(expiresAt)
                .build());
        String suspendedPasswordHash = userRepository.findById(suspended.getId()).orElseThrow().getPassword();
        String deletedPasswordHash = userRepository.findById(deleted.getId()).orElseThrow().getPassword();

        assertThrows(IllegalArgumentException.class,
                () -> passwordResetService.resetPassword(suspendedToken, "NewPassword456"));
        assertThrows(IllegalArgumentException.class,
                () -> passwordResetService.resetPassword(deletedToken, "NewPassword456"));
        assertEquals(suspendedPasswordHash, userRepository.findById(suspended.getId()).orElseThrow().getPassword());
        assertEquals(deletedPasswordHash, userRepository.findById(deleted.getId()).orElseThrow().getPassword());
    }

    private User saveUser(String email, UserRole role, AccountStatus status, String password) {
        return userRepository.saveAndFlush(User.builder()
                .email(email)
                .password(password == null ? null : passwordEncoder.encode(password))
                .role(role)
                .status(status)
                .build());
    }

    private Map<String, List<Map<String, Object>>> snapshotBusinessTables() {
        Map<String, List<Map<String, Object>>> snapshots = new LinkedHashMap<>();
        snapshots.put("vendors", jdbcTemplate.queryForList("SELECT * FROM vendors ORDER BY id"));
        snapshots.put("products", jdbcTemplate.queryForList("SELECT * FROM products ORDER BY id"));
        snapshots.put("product_variants", jdbcTemplate.queryForList("SELECT * FROM product_variants ORDER BY id"));
        snapshots.put("product_images",
                jdbcTemplate.queryForList("SELECT * FROM product_images ORDER BY product_id, image_url"));
        snapshots.put("orders", jdbcTemplate.queryForList("SELECT * FROM orders ORDER BY id"));
        snapshots.put("order_items", jdbcTemplate.queryForList("SELECT * FROM order_items ORDER BY id"));
        snapshots.put("reviews", jdbcTemplate.queryForList("SELECT * FROM reviews ORDER BY id"));
        snapshots.put("brands", jdbcTemplate.queryForList("SELECT * FROM brands ORDER BY id"));
        snapshots.put("vendor_requests", jdbcTemplate.queryForList("SELECT * FROM vendor_requests ORDER BY id"));
        snapshots.put("clients", jdbcTemplate.queryForList("SELECT * FROM clients ORDER BY id"));
        return snapshots;
    }

    private Number numberValue(Map<String, Object> row, String columnName) {
        return (Number) value(row, columnName);
    }

    private Object value(Map<String, Object> row, String columnName) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(columnName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private record PasswordResetEmail(String to, String token) {
    }

    private static class RecordingEmailService extends EmailService {
        private final List<PasswordResetEmail> passwordResetEmails = new ArrayList<>();
        private final List<String> googleSignInReminders = new ArrayList<>();

        private RecordingEmailService() {
            super(null);
        }

        @Override
        public void sendPasswordResetEmail(String to, String token) {
            passwordResetEmails.add(new PasswordResetEmail(to, token));
        }

        @Override
        public void sendGoogleSignInReminder(String to) {
            googleSignInReminders.add(to);
        }
    }
}
